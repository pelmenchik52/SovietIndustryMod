package com.sovietindustry.api;

/** Pylon that hangs bundled conductors. */
public interface IBundledPylon {
    int getStringsPerMount();

    double getStringSpacing();

    int getWiresPerString();

    double getWireSpacing();

    double[] getBundleAxis(double spanX, double spanZ);
}
