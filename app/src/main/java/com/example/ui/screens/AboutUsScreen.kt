package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalBookBridgeColors
import com.example.ui.theme.LoraFontFamily

@Composable
fun AboutUsScreen(modifier: Modifier = Modifier) {
    val extra = LocalBookBridgeColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val logoPreview = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.app_icon_bookbridge)
                        } else null
                        AsyncImage(
                            model = R.drawable.app_icon_bookbridge,
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "About BookBridge",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = LoraFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Digital Public Library & Book Exchange",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "BookBridge is a Digital Public Library and Book Exchange platform designed to make reading more accessible and affordable for students and everyday readers.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Discover 54 real books across computer science, engineering, mathematics, science, and classic literature, access legitimate online reading resources, maintain personal reading histories, and exchange books directly with other readers — completely independent and privacy-friendly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Our Core Aims",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LoraFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            GoalRow(Icons.Outlined.AutoStories, "Encourage Reading Habits", "Provide distraction-free reading comfort with Light, Dark, and Eye Protection sepia modes.")
        }
        item {
            GoalRow(Icons.Outlined.Savings, "Reduce Book Purchasing Costs", "Connect students with legitimate free open-access editions and reader-to-reader book swaps.")
        }
        item {
            GoalRow(Icons.Outlined.Public, "Promote Knowledge Sharing", "Celebrate open public libraries including Project Gutenberg, Open Library, and university textbooks.")
        }
        item {
            GoalRow(Icons.Outlined.School, "Improve Educational Access", "Organize academic and literary resources cleanly across ten curated genres with instant search.")
        }
        item {
            GoalRow(Icons.Outlined.SwapHoriz, "Encourage Book Exchange & Reuse", "Keep printed books circulating sustainably through direct peer-to-peer exchanges (swap only).")
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Legitimate Reading Sources",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SourceCheck("Project Gutenberg — Verified public domain classics")
                    SourceCheck("Open Library — Authorized previews & lending catalog")
                    SourceCheck("MIT OpenCourseWare & Caltech — Open academic editions")
                    SourceCheck("Author Open Editions — Legal free textbooks & guides")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        }
    }
}

@Composable
private fun GoalRow(icon: ImageVector, title: String, subtitle: String) {
    val extra = LocalBookBridgeColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = extra.cardGlassSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SourceCheck(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.CheckCircleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
