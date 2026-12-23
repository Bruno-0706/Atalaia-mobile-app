package com.example.atalaia.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.atalaia.R

@Composable
fun AtalaiaLogo() {

    Surface(
        modifier = Modifier.size(148.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFD8DADE)
    ) {
        Image(
            painter = painterResource(
                id = R.drawable.logo_atalaia
            ),
            contentDescription = "Logo do Atalaia",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        )
    }
}