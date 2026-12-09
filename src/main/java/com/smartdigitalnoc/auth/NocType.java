package com.smartdigitalnoc.auth;

public enum NocType {
    INTERNSHIP("Internship"),
    INDUSTRIAL_VISIT("Industrial Visit"),
    HIGHER_STUDIES("Higher Studies"),
    HACKATHON("Hackathon"),
    OTHER("Other");

    private final String label;

    NocType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
