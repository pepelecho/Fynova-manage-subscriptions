package com.trama.fynova.core.designsystem.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Muestra una imagen guardada por [com.trama.fynova.data.logo.LogoStorage]. Ya está reducida (256 px). */
@Composable
fun LogoImage(path: String, contentDescription: String?, modifier: Modifier = Modifier.fillMaxSize()) {
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            if (File(path).exists()) BitmapFactory.decodeFile(path)?.asImageBitmap() else null
        }
    }
    bitmap?.let { Image(it, contentDescription, modifier, contentScale = ContentScale.Crop) }
}
