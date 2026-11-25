/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.StoredImages
import com.telen.easylineup.domain.usecases.exceptions.ImageCopyException
import kotlinx.coroutines.withContext

/**
 * Keeps the app's own copy of a photo just picked and returns its URI: a link to the gallery's
 * file would break with it. Fails with [ImageCopyException] if the photo can't be copied, rather
 * than keeping a link that breaks later.
 */
class StorePickedImage(
    private val storedImages: StoredImages,
    private val dispatchers: DispatcherProvider
) {
    suspend operator fun invoke(uri: String): Result<String> = runCatchingCancellable {
        withContext(dispatchers.io()) {
            storedImages.copyIn(uri) ?: throw ImageCopyException()
        }
    }
}
