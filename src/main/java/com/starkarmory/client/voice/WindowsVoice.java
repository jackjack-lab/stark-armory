package com.starkarmory.client.voice;

import com.sun.jna.platform.win32.COM.COMLateBindingObject;
import com.sun.jna.platform.win32.COM.IDispatch;
import com.sun.jna.WString;
import com.sun.jna.platform.win32.COM.COMUtils;
import com.sun.jna.platform.win32.Guid;
import com.sun.jna.platform.win32.OaIdl;
import com.sun.jna.platform.win32.OleAuto;
import com.sun.jna.platform.win32.Variant.VARIANT;
import com.sun.jna.platform.win32.WinDef;
import java.util.ArrayList;
import java.util.List;

/** The voices that come with Windows. They work without a network and nothing said leaves the computer. Everything here runs on one thread. */
final class WindowsVoice {
    private static final String MORE_VOICES = "HKEY_LOCAL_MACHINE\\SOFTWARE\\Microsoft\\Speech_OneCore\\Voices";
    private static final int XML = 8;
    private static final WinDef.LCID LOCALE = new WinDef.LCID(0x0400);
    private final Com speaker = new Com("SAPI.SpVoice");
    private final List<Com> tokens = new ArrayList<>();
    private final List<Voices.Voice> voices = new ArrayList<>();

    private static final class Com extends COMLateBindingObject {
        private Com(String name) {
            super(name, false);
        }

        private Com(IDispatch dispatch) {
            super(dispatch);
        }

        private VARIANT call(String name, VARIANT... args) {
            return this.invoke(name, args);
        }

        private int number(String name) {
            return this.getIntProperty(name);
        }

        private void put(String name, int value) {
            this.setProperty(name, value);
        }

        private void link(String name, Com value) {
            // The library only writes values, and this property wants the object itself.
            OleAuto.DISPPARAMS.ByReference params = new OleAuto.DISPPARAMS.ByReference();
            params.setArgs(new VARIANT[]{new VARIANT(value.getIDispatch())});
            params.setRgdispidNamedArgs(new OaIdl.DISPID[]{OaIdl.DISPID_PROPERTYPUT});
            OaIdl.DISPIDByReference id = new OaIdl.DISPIDByReference();
            COMUtils.checkRC(this.getIDispatch().GetIDsOfNames(new Guid.REFIID(Guid.IID_NULL), new WString[]{new WString(name)}, 1, LOCALE, id));
            COMUtils.checkRC(this.getIDispatch().Invoke(
                id.getValue(), new Guid.REFIID(Guid.IID_NULL), LOCALE, new WinDef.WORD(OleAuto.DISPATCH_PROPERTYPUTREF), params, null, null, null
            ));
        }
    }

    WindowsVoice() {
        this.add(new Com((IDispatch)this.speaker.call("GetVoices", new VARIANT(""), new VARIANT("")).getValue()));
        try {
            Com category = new Com("SAPI.SpObjectTokenCategory");
            category.call("SetId", new VARIANT(MORE_VOICES), new VARIANT(false));
            this.add(new Com((IDispatch)category.call("EnumerateTokens", new VARIANT(""), new VARIANT("")).getValue()));
        } catch (RuntimeException e) {
            // Older versions of Windows only have the first list.
        }
    }

    private void add(Com list) {
        int count = list.number("Count");
        for (int i = 0; i < count; i++) {
            Com token = new Com((IDispatch)list.call("Item", new VARIANT(i)).getValue());
            this.tokens.add(token);
            this.voices.add(new Voices.Voice(
                token.call("GetDescription", new VARIANT(0)).stringValue(),
                token.call("GetAttribute", new VARIANT("Language")).stringValue(),
                "Female".equalsIgnoreCase(token.call("GetAttribute", new VARIANT("Gender")).stringValue())
            ));
        }
    }

    List<Voices.Voice> voices() {
        return this.voices;
    }

    /** Returns when the last word has been said. */
    void say(String text, String language, boolean female, float volume) {
        int pick = Voices.pick(this.voices, language, female);
        if (pick < 0) {
            return;
        }

        this.speaker.link("Voice", this.tokens.get(pick));
        this.speaker.put("Volume", Math.round(volume * 100.0F));
        this.speaker.put("Rate", 1);
        String safe = text.replace("&", "&amp;").replace("<", " ").replace(">", " ");
        // Without a voice of the right sex the other one is lowered or raised.
        int pitch = this.voices.get(pick).female() == female ? 0 : female ? 6 : -8;
        this.speaker.call("Speak", new VARIANT("<pitch absmiddle=\"" + pitch + "\">" + safe + "</pitch>"), new VARIANT(XML));
    }
}
