package com.admitflow.auth;

/** Staff roles from BRD §6. Stored by name in {@code staff_role_assignment.role_code}. */
public enum StaffRole {
    ADMINISTRATOR,
    VERIFIER,
    ACCOUNTS,
    PRINCIPAL
}
