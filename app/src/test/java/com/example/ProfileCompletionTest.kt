package com.example

import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileCompletionTest {

    @Test
    fun newGoogleRiderWithoutMobileRequiresCompletion() {
        val profile = UserProfile(
            id = "u1",
            displayName = "Ahmed Ali",
            email = "ahmed@gmail.com",
            mobileNumber = "",
            preferredRole = UserRole.RIDER.name,
            hasRiderAccount = true
        )
        assertTrue(profile.requiresProfileCompletion(isAdmin = false))
    }

    @Test
    fun riderWithPlaceholderNameOrShortNameRequiresCompletion() {
        val placeholder1 = UserProfile(
            id = "u2",
            displayName = "Cargo User",
            mobileNumber = "01012345678",
            preferredRole = UserRole.RIDER.name,
            hasRiderAccount = true
        )
        val placeholder2 = placeholder1.copy(displayName = "Cargo Rider")
        val tooShort = placeholder1.copy(displayName = "AB")

        assertTrue(placeholder1.requiresProfileCompletion(isAdmin = false))
        assertTrue(placeholder2.requiresProfileCompletion(isAdmin = false))
        assertTrue(tooShort.requiresProfileCompletion(isAdmin = false))
    }

    @Test
    fun riderWithShortMobileRequiresCompletion() {
        val profile = UserProfile(
            id = "u3",
            displayName = "Mona Hassan",
            mobileNumber = "010123",
            preferredRole = UserRole.RIDER.name,
            hasRiderAccount = true
        )
        assertTrue(profile.requiresProfileCompletion(isAdmin = false))
    }

    @Test
    fun completeRiderDoesNotRequireCompletion() {
        val profile = UserProfile(
            id = "u4",
            displayName = "Sara Mahmoud",
            email = "sara@gmail.com",
            mobileNumber = "01012345678",
            preferredRole = UserRole.RIDER.name,
            hasRiderAccount = true
        )
        assertFalse(profile.requiresProfileCompletion(isAdmin = false))
    }

    @Test
    fun newGoogleCaptainWithAutoPlateOrMissingDocsRequiresCompletion() {
        val autoPlate = UserProfile(
            id = "c1",
            displayName = "Omar Khaled",
            mobileNumber = "01112345678",
            preferredRole = UserRole.DRIVER.name,
            hasCaptainAccount = true,
            hasRiderAccount = false,
            vehicleType = VehicleType.CAR.name,
            vehicleMakeModel = "Toyota Camry",
            vehicleColor = "Black",
            vehiclePlate = "EMB-1A2",
            docsUploadedCount = 5L,
            verificationStatus = "PENDING"
        )
        assertTrue(autoPlate.requiresProfileCompletion(isAdmin = false))

        val missingDocs = autoPlate.copy(
            vehiclePlate = "ABC 1234",
            docsUploadedCount = 3L
        )
        assertTrue(missingDocs.requiresProfileCompletion(isAdmin = false))
    }

    @Test
    fun completePendingCaptainDoesNotRequireCompletion() {
        val captain = UserProfile(
            id = "c2",
            displayName = "Youssef Adel",
            mobileNumber = "01212345678",
            preferredRole = UserRole.DRIVER.name,
            hasCaptainAccount = true,
            hasRiderAccount = false,
            vehicleType = VehicleType.CAR.name,
            vehicleMakeModel = "Hyundai Elantra",
            vehicleColor = "Silver",
            vehiclePlate = "ABC 4567",
            docsUploadedCount = 5L,
            verificationStatus = "PENDING"
        )
        assertFalse(captain.requiresProfileCompletion(isAdmin = false))
    }

    @Test
    fun verifiedCaptainWithValidNameAndMobileDoesNotRequireDocsReupload() {
        val verified = UserProfile(
            id = "c3",
            displayName = "Karim Nabil",
            mobileNumber = "01512345678",
            preferredRole = UserRole.DRIVER.name,
            hasCaptainAccount = true,
            hasRiderAccount = true,
            vehicleType = VehicleType.CAR.name,
            vehicleMakeModel = "Toyota Corolla",
            vehicleColor = "White",
            vehiclePlate = "EMB-XYZ",
            docsUploadedCount = 0L,
            verificationStatus = "VERIFIED"
        )
        assertFalse(verified.requiresProfileCompletion(isAdmin = false))
    }

    @Test
    fun adminAlwaysBypassesCompletionGate() {
        val incompleteAdmin = UserProfile(
            id = "admin1",
            displayName = "",
            mobileNumber = ""
        )
        assertFalse(incompleteAdmin.requiresProfileCompletion(isAdmin = true))
    }
}
