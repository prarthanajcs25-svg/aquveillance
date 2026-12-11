package com.aquveillance.exceptions;

public class LakeNotFoundException extends AquveillanceException {
    public LakeNotFoundException(int lakeId) { super("No lake found with id " + lakeId); }
}
