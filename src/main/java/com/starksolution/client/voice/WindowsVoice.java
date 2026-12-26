package com.starksolution.client.voice;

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
import java.util.function.BooleanSupplier;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** The voices that come with Windows. They work without a network and nothing said leaves the computer. Everything here runs on one thread. */
final class WindowsVoice {
    private static final String MORE_VOICES = "HKEY_LOCAL_MACHINE\\SOFTWARE\\Microsoft\\Speech_OneCore\\Voices";
    private static final int XML = 8;
    static final int RATE = 22050;
    /** 22 kHz, 16 bit, one channel. */
    private static final int FORMAT = 22;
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

        private IDispatch object(String name) {
            return this.getAutomationProperty(name);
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

    /** Returns when the last word has been said, or as soon as nobody wants to hear it any more. */
    void say(String text, String language, boolean female, float volume, BooleanSupplier wanted) throws LineUnavailableException {
        int pick = Voices.pick(this.voices, language, female);
        if (pick >= 0) {
            play(VoiceShape.shape(this.read(text, pick, female), RATE, Voices.manner(this.voices.get(pick), female).size(), female), volume, wanted);
        }
    }

    /** What Windows makes of it, not yet heard by anybody. */
    float[] read(String text, int pick, boolean female) {
        Voices.Manner manner = Voices.manner(this.voices.get(pick), female);
        Com memory = new Com("SAPI.SpMemoryStream");
        new Com(memory.object("Format")).put("Type", FORMAT);
        this.speaker.link("AudioOutputStream", memory);
        this.speaker.link("Voice", this.tokens.get(pick));
        this.speaker.put("Volume", 100);
        this.speaker.put("Rate", manner.rate());
        String safe = text.replace("&", "&amp;").replace("<", " ").replace(">", " ");
        this.speaker.call("Speak", new VARIANT("<pitch absmiddle=\"" + manner.pitch() + "\">" + safe + "</pitch>"), new VARIANT(XML));
        VARIANT data = memory.call("GetData");
        if (!(data.getValue() instanceof OaIdl.SAFEARRAY bytes)) {
            return new float[0];
        }

        try {
            int count = (bytes.getUBound(0) - bytes.getLBound(0) + 1) / 2;
            short[] samples = bytes.accessData().getShortArray(0L, count);
            bytes.unaccessData();
            float[] said = new float[count];
            for (int i = 0; i < count; i++) {
                said[i] = samples[i] / 32768.0F;
            }

            return said;
        } finally {
            OleAuto.INSTANCE.VariantClear(data);
        }
    }

    private static void play(float[] sound, float volume, BooleanSupplier wanted) throws LineUnavailableException {
        byte[] bytes = new byte[sound.length * 2];
        for (int i = 0; i < sound.length; i++) {
            int value = Math.round(sound[i] * volume * 32767.0F);
            bytes[2 * i] = (byte)value;
            bytes[2 * i + 1] = (byte)(value >> 8);
        }

        try (SourceDataLine line = AudioSystem.getSourceDataLine(new AudioFormat(RATE, 16, 2, true, false))) {
            line.open();
            line.start();
            int step = RATE / 10 * 4;
            for (int at = 0; at < bytes.length && wanted.getAsBoolean(); at += step) {
                line.write(bytes, at, Math.min(step, bytes.length - at));
            }

            if (wanted.getAsBoolean()) {
                line.drain();
            }
        }
    }
}
