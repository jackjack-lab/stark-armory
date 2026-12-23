package com.starkarmory.acheron;

import com.starkarmory.gadget.Disruptable;

/** A thing of the Consortium with nobody inside: a pulse stops it for a while. */
public interface AcheronMachine extends Disruptable {
    boolean disrupted();
}
