package com.anemiaguard.person.domain.model;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record Person(
        Long id,
        Long userId,              // nullable — optional link to an auth User
        DocumentType documentType,// nullable — not required at registration
        String documentNumber,    // nullable — must be set together with documentType
        String firstName,         // required
        String paternalSurname,   // nullable — may be absent in OAuth profiles
        String maternalSurname,   // nullable — may be absent in OAuth profiles
        LocalDate dateOfBirth,    // nullable — absent in partial OAuth profiles
        Gender gender,            // nullable
        String phone,             // nullable
        String countryCode,       // nullable — ISO 3166-1 alpha-2, e.g. "PE"
        String ubigeo,            // nullable — Peru 6-digit UBIGEO (only when countryCode = "PE")
        OffsetDateTime createdAt
) {
    public Person {
        Objects.requireNonNull(firstName, "firstName required");
        if ((documentType == null) != (documentNumber == null)) {
            throw new IllegalArgumentException(
                    "documentType and documentNumber must both be set or both be null");
        }
    }

    // RENIEC-style when surnames are present: PATERNAL MATERNAL, First Names
    public String fullName() {
        String surnames = Stream.of(paternalSurname, maternalSurname)
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" "));
        return surnames.isEmpty() ? firstName : surnames + ", " + firstName;
    }

    public Person withUserId(Long newUserId) {
        return new Person(id, newUserId, documentType, documentNumber,
                firstName, paternalSurname, maternalSurname, dateOfBirth, gender, phone,
                countryCode, ubigeo, createdAt);
    }
}
