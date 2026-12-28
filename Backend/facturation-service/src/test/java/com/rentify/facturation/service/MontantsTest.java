package com.rentify.facturation.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MontantsTest {
    @Test
    void arronditAuMillimeEtSoldeSansErreurFlottante() {
        assertEquals(0.0, Montants.reste(0.3, 0.1 + 0.2));
        assertEquals(3.142, Montants.arrondir(3.14159));
        assertEquals(70.001, Montants.reste(120.001, 50));
        assertEquals(0.0, Montants.reste(12, 20));
    }
}
