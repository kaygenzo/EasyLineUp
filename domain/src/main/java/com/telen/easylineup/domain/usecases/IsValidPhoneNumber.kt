/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.ports.PhoneNumberValidator

/**
 * Whether [phone] is a phone number, as written by hand: the spaces and parentheses that group
 * its digits ("+33 6 12 34 56 78", "+33 (0)6 12 34 56 78") are layout, not part of it - the
 * platform's check refuses them, and with them most numbers as people actually type them.
 */
class IsValidPhoneNumber(private val phoneNumberValidator: PhoneNumberValidator) {
    operator fun invoke(phone: String?): Boolean {
        return phone.takeIf { !it.isNullOrEmpty() }?.let {
            phoneNumberValidator.isGlobalPhoneNumber(it.filterNot { c -> c.isLayout() })
        } ?: true
    }

    private fun Char.isLayout() = isWhitespace() || this == '(' || this == ')'
}
