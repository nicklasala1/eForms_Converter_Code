package com.eformconverter;

public interface ConversionControl {

    boolean isCancelled();

    void checkPause() throws InterruptedException;
}
