package com.sovietindustry.api;

import net.minecraft.util.Vec3;

/** A support of the contact network. Positions are relative to the block corner; null if not carried. */
public interface ICatenary {
    /** Messenger cable; a support that has it also has the contact wire as mount 0. */
    Vec3 getMessengerPos();

    Vec3 getFeederPos();
}
