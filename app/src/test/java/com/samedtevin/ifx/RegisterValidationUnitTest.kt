package com.samedtevin.ifx

import com.samedtevin.ifx.register.ui.RegisterFormData
import com.samedtevin.ifx.register.ui.RegisterViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RegisterValidationUnitTest {

    @Test
    fun validateStep2_acceptsTurkishAndInternationalUnicodeNames() {
        val vm = RegisterViewModel()
        val unicodePairs = listOf(
            "Şevval" to "Çağlayan",
            "Ömer" to "Ünlü",
            "İbrahim" to "Gökhan",
            "Chloé" to "Müller",
            "José" to "García",
            "محمد" to "أحمد",
            "太郎" to "山田"
        )
        unicodePairs.forEach { (first, last) ->
            vm.setFormData(
                RegisterFormData(
                    firstName = first,
                    lastName = last,
                    phone = "555 123 4567",
                    dateOfBirth = "15 / 05 / 2000",
                    country = "Turkey"
                )
            )
            assertTrue("Expected $first $last to pass validation", vm.validateStep2())
            assertNull(vm.stepErrors.value.firstNameError)
            assertNull(vm.stepErrors.value.lastNameError)
        }
    }

    @Test
    fun validateStep2_rejectsImpossibleCalendarDatesAndUnderageUsers() {
        val vm = RegisterViewModel()

        // Feb 31 is not a valid calendar date
        vm.setFormData(
            RegisterFormData(
                firstName = "Samed",
                lastName = "Tevin",
                phone = "555 123 4567",
                dateOfBirth = "31 / 02 / 2000",
                country = "Turkey"
            )
        )
        assertFalse(vm.validateStep2())
        assertNotNull(vm.stepErrors.value.dateOfBirthError)
        assertEquals("", vm.uiState.value.computedAge)

        // Under 13 years old must be rejected dynamically
        val today = Calendar.getInstance()
        val tenYearsAgo = today.get(Calendar.YEAR) - 10
        vm.setFormData(
            vm.uiState.value.copy(dateOfBirth = "10 / 06 / $tenYearsAgo")
        )
        assertFalse(vm.validateStep2())
        assertNotNull(vm.stepErrors.value.dateOfBirthError)

        // 22 years old must pass and compute a non-empty dynamic age
        val twentyTwoYearsAgo = today.get(Calendar.YEAR) - 22
        vm.setFormData(
            vm.uiState.value.copy(dateOfBirth = "01 / 01 / $twentyTwoYearsAgo")
        )
        assertTrue(vm.validateStep2())
        assertNull(vm.stepErrors.value.dateOfBirthError)
        assertEquals("Age 22", vm.uiState.value.computedAge)
    }

    @Test
    fun validateStep1_enforcesEmailPasswordMatchAndTerms() {
        val vm = RegisterViewModel()
        vm.setFormData(
            RegisterFormData(
                email = "invalid-email",
                password = "short",
                confirmPassword = "other",
                termsAccepted = false
            )
        )
        assertFalse(vm.validateStep1())
        assertNotNull(vm.stepErrors.value.emailError)
        assertNotNull(vm.stepErrors.value.passwordError)
        assertNotNull(vm.stepErrors.value.confirmPasswordError)
        assertNotNull(vm.stepErrors.value.termsError)

        vm.setFormData(
            RegisterFormData(
                email = "samed@altinbas.edu.tr",
                password = "StrongPass1",
                confirmPassword = "StrongPass1",
                termsAccepted = true
            )
        )
        assertTrue(vm.validateStep1())
    }
}
