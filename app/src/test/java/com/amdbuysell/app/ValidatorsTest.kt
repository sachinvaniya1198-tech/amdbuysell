package com.amdbuysell.app

import com.amdbuysell.app.core.Validators
import com.amdbuysell.app.core.toRupees
import org.junit.Assert.*
import org.junit.Test

class ValidatorsTest {
    @Test fun email_valid_and_invalid() {
        assertTrue(Validators.isValidEmail("sachin@example.com"))
        assertFalse(Validators.isValidEmail("sachin@"))
        assertFalse(Validators.isValidEmail(""))
    }

    @Test fun password_needs_letters_digits_and_length() {
        assertTrue(Validators.isValidPassword("abcd1234"))
        assertFalse(Validators.isValidPassword("abcdefgh"))
        assertFalse(Validators.isValidPassword("12345678"))
        assertFalse(Validators.isValidPassword("ab12"))
    }

    @Test fun indian_phone_normalisation() {
        assertEquals("+919876543210", Validators.normalizeIndianPhone("98765 43210"))
        assertEquals("+919876543210", Validators.normalizeIndianPhone("+91 98765-43210"))
        assertEquals("+919876543210", Validators.normalizeIndianPhone("09876543210"))
        assertNull(Validators.normalizeIndianPhone("1234567890"))
        assertNull(Validators.normalizeIndianPhone("98765"))
    }

    @Test fun title_and_description_limits() {
        assertNotNull(Validators.titleError("short"))
        assertNull(Validators.titleError("iPhone 13 128GB"))
        assertNotNull(Validators.titleError("x".repeat(71)))
        assertNotNull(Validators.descriptionError("too short"))
        assertNull(Validators.descriptionError("Well maintained, single owner, bill available."))
    }

    @Test fun price_validation() {
        assertNull(Validators.priceError("0"))
        assertNull(Validators.priceError("25000"))
        assertNotNull(Validators.priceError(""))
        assertNotNull(Validators.priceError("-5"))
    }

    @Test fun search_tokens_are_lowercase_unique() {
        assertEquals(listOf("iphone", "13", "pro"), Validators.searchTokens("iPhone 13 Pro, iphone!"))
    }

    @Test fun rupee_formatting_uses_indian_grouping() {
        assertEquals("₹ 999", 999L.toRupees())
        assertEquals("₹ 25,000", 25000L.toRupees())
        assertEquals("₹ 12,34,567", 1234567L.toRupees())
    }
}
