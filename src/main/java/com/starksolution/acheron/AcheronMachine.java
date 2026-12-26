package com.starksolution.acheron;

import com.starksolution.gadget.Disruptable;

/** A thing of the Consortium with nobody inside: a pulse stops it for a while. */
public interface AcheronMachine extends Disruptable {
    boolean disrupted();
}
