package com.admitflow.cycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** A kind of document, e.g. the CET score card (table {@code document_type}, V3). */
@Entity
public class DocumentType {

    @Id
    @Column(name = "document_type_id")
    private UUID id;

    private UUID institutionId;
    private String documentCode;
    private String documentName;

    protected DocumentType() {
    }

    public UUID getId() {
        return id;
    }
}
