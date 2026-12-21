package com.policyboss.policybosspro.feature.pospDocs

import com.policyboss.policybosspro.feature.pospDocs.model.*
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator as V
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PospDocValidatorTest {

    private val today = LocalDate.of(2026, 12, 19)

    private fun ok(error: String?) = assertNull(error)
    private fun bad(error: String?) = assertNotNull(error)

    @Test fun `pan must be a personal pan`() {
        ok(V.pan("ABCPX1234Z"))
        bad(V.pan("ABCCX1234Z")) // a company's PAN
        bad(V.pan("ABCPX1234"))
        bad(V.pan("abcpx1234z"))
        bad(V.pan(""))
    }

    @Test fun `age counts from the birthday`() {
        ok(V.adultDob("19/12/2008", today))
        bad(V.adultDob("20/12/2008", today))
        bad(V.adultDob("31/02/1990", today)) // not a real date
        bad(V.adultDob("", today))
    }

    @Test fun `account number`() {
        ok(V.accountNumber("12345"))
        ok(V.accountNumber("12345678901234567890"))
        bad(V.accountNumber("1234"))
        bad(V.accountNumber("123456789012345678901"))
        bad(V.accountNumber("000000"))
    }

    @Test fun `ifsc, pincode and gst formats`() {
        ok(V.ifsc("ABCD0123456")); ok(V.ifsc("ABCD0A1B2C3"))
        bad(V.ifsc("ABCD1123456")); bad(V.ifsc("abcd0123456")); bad(V.ifsc("ABCD012345"))
        ok(V.pincode("400001")); bad(V.pincode("012345")); bad(V.pincode("4000"))
        ok(V.gstNumber("27ABCPX1234Z1Z5")); bad(V.gstNumber("27ABCPX1234Z1A5")); bad(V.gstNumber(""))
    }

    @Test fun `file size is above zero and at most 2 MB`() {
        bad(V.fileSize(0)); ok(V.fileSize(1))
        ok(V.fileSize(2L * 1024 * 1024)); bad(V.fileSize(2L * 1024 * 1024 + 1))
    }

    @Test fun `address lines`() {
        bad(V.addressLine("", required = true)); ok(V.addressLine("", required = false))
        bad(V.addressLine("ab", required = false)); ok(V.addressLine("abc", required = true))
        ok(V.addressLine("a".repeat(50), required = true)); bad(V.addressLine("a".repeat(51), required = true))
        bad(V.addressLine("12 xxx road", required = true))
    }

    @Test fun `parent and child are at least 15 years apart`() {
        val user = "01/01/1990"
        ok(V.nomineeDob("01/01/1975", PospNomineeRelation.MOTHER, user, today))
        bad(V.nomineeDob("02/01/1975", PospNomineeRelation.FATHER, user, today))
        ok(V.nomineeDob("01/01/2005", PospNomineeRelation.SON, user, today))
        bad(V.nomineeDob("31/12/2004", PospNomineeRelation.DAUGHTER, user, today))
        ok(V.nomineeDob("01/01/1991", PospNomineeRelation.SPOUSE, user, today))
        bad(V.nomineeDob("20/12/2026", PospNomineeRelation.SPOUSE, user, today)) // future
        ok(V.nomineeDob("01/01/1989", PospNomineeRelation.MOTHER, "", today)) // own date unknown
    }

    @Test fun `nominee self needs no name or date`() {
        assertTrue(V.nominee(PospNomineeState(PospNomineeRelation.SELF), "").isEmpty())
        assertEquals(
            setOf(PospField.NOMINEE_NAME, PospField.NOMINEE_DOB),
            V.nominee(PospNomineeState(PospNomineeRelation.SPOUSE), "").keys
        )
        assertEquals(setOf(PospField.NOMINEE_RELATION), V.nominee(PospNomineeState(), "").keys)
    }

    @Test fun `voter id needs both sides, other proofs one`() {
        val address = PospAddressState(
            proof = PospAddressProof.VOTER_ID, frontUri = "f", line1 = "Street 1",
            pincode = "400001", city = "C", state = "S"
        )
        assertFalse(address.hasRequiredFiles)
        assertEquals(setOf(PospField.PROOF_BACK), V.address(address).keys)

        val both = address.copy(backUri = "b")
        assertTrue(both.hasRequiredFiles)
        assertTrue(V.address(both).isEmpty())

        val passport = both.withProof(PospAddressProof.PASSPORT)
        assertNull(passport.backUri)
        assertTrue(passport.hasRequiredFiles)
        assertTrue(V.address(passport).isEmpty())
    }

    @Test fun `a new pincode clears city and state`() {
        val state = PospAddressState(pincode = "400001", cityOptions = listOf("A", "B"), city = "A", state = "S")
        val changed = state.withPincode("400002")
        assertEquals("", changed.city); assertEquals("", changed.state); assertTrue(changed.cityOptions.isEmpty())
        assertEquals(state, state.withPincode("400001"))
    }

    @Test fun `editing a verified pan or account removes Valid`() {
        val pan = PospPanState("f", "ABCPX1234Z", "N", "01/01/1990", stage = PospVerifyStage.VERIFIED)
        assertEquals(pan, pan.withPan("ABCPX1234Z"))
        val editedPan = pan.withPan("ABCPX1234Y")
        assertEquals(PospVerifyStage.READ, editedPan.stage)
        assertEquals("", editedPan.name)
        assertEquals("f", editedPan.fileUri)

        val bank = PospBankState("f", "12345", "ABCD0123456", "B", "Br", true, PospVerifyStage.VERIFIED)
        listOf(bank.withAccountNumber("123456"), bank.withIfsc("ABCD0123457")).forEach {
            assertEquals(PospVerifyStage.READ, it.stage)
            assertEquals("", it.bankName)
            assertFalse(it.isBankFromApi)
        }
        assertEquals(PospVerifyStage.NOT_READ, bank.withFile("new").stage)
    }

    @Test fun `gst is only checked when asked and registered`() {
        val base = PospOtherDetailsState(PospMaritalStatus.SINGLE, hasSalesExperience = false, hasConsent = true)
        assertEquals(setOf(PospField.GST), V.otherDetails(base).keys)
        assertTrue(V.otherDetails(base.copy(isGstAsked = false)).isEmpty())
        assertTrue(V.otherDetails(base.withGst(false)).isEmpty())
        assertEquals(setOf(PospField.GST_NUMBER, PospField.GST_FILE), V.otherDetails(base.withGst(true)).keys)
        val off = base.withGst(true).copy(gstNumber = "27ABCPX1234Z1Z5", gstFileUri = "f").withGst(false)
        assertEquals("", off.gstNumber); assertNull(off.gstFileUri)
        assertEquals(setOf(PospField.CONSENT), V.otherDetails(base.withGst(false).copy(hasConsent = false)).keys)
    }

    @Test fun `the list continues at the first step that needs the user`() {
        assertEquals(PospDocStep.SELF_PHOTO, PospDocListState().nextStep)
        assertFalse(PospDocListState().isStarted)
        fun list(vararg s: PospDocStatus) =
            PospDocListState(PospDocStep.entries.mapIndexed { i, step -> PospDocListItem(step, s.getOrElse(i) { PospDocStatus.NOT_STARTED }) })
        assertEquals(PospDocStep.PAN, list(PospDocStatus.VERIFIED, PospDocStatus.VERIFICATION_PENDING).nextStep)
        assertEquals(PospDocStep.EDUCATION, list(PospDocStatus.VERIFIED, PospDocStatus.REJECTED, PospDocStatus.VERIFIED).nextStep)
        assertNull(list(*Array(7) { PospDocStatus.VERIFIED }).nextStep)
        assertEquals("3/7", PospDocStep.PAN.label)
    }
}
