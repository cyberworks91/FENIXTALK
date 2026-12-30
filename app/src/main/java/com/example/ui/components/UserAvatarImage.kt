package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.UserProfile
import com.example.ui.theme.SignalAmber
import java.io.File

@Composable
fun UserAvatarImage(
    profile: UserProfile,
    size: Dp = 48.dp,
    borderWidth: Dp = 1.5.dp,
    borderColor: Color = SignalAmber.copy(alpha = 0.65f),
    iconTint: Color = SignalAmber,
    backgroundColor: Color = SignalAmber.copy(alpha = 0.16f),
    iconSize: Dp = size * 0.48f,
    modifier: Modifier = Modifier
) {
    val photoFile = remember(profile.avatarPhotoPath) {
        profile.avatarPhotoPath
            .takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, CircleShape)
    ) {
        if (photoFile != null) {
            AsyncImage(
                model = photoFile,
                contentDescription = "Foto de perfil de ${profile.displayName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = avatarIconFor(profile.avatarOption),
                contentDescription = "Icono de perfil",
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
