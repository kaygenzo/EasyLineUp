package com.telen.easylineup.domain.ports

/**
 * Checks the format of phone numbers.
 */
interface PhoneNumberValidator {
    /**
     * Tells whether a text is written as a phone number: an optional leading `+`, then only digits,
     * dots and dashes.
     *
     * @param phone the text to check, without spaces or parentheses
     * @return true if [phone] has the format of a phone number
     */
    fun isGlobalPhoneNumber(phone: String): Boolean
}
