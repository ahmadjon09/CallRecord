package uz.ovozdaftar.app.domain.model

/** A phone-number entry read locally from Android Contacts after the user grants access. */
data class DeviceContact(
    val contactId: Long,
    val displayName: String,
    val phoneNumber: String,
)
