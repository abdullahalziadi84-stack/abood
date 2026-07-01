package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.NutriViewModel
import java.io.ByteArrayOutputStream

@Composable
fun FoodScannerScreen(viewModel: NutriViewModel) {
    val context = LocalContext.current
    val isScanning by viewModel.isScanning.collectAsState()
    val scanError by viewModel.scanError.collectAsState()
    val logs by viewModel.allLogs.collectAsState()

    // Last successful scan log of type food_analysis (which we write in Arabic)
    val lastScannedFood = logs.firstOrNull { it.type == "food_analysis" }

    // Launchers for Image Capture & Photo Picker
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
        onResult = { bitmap ->
            try {
                if (bitmap != null) {
                    val base64 = bitmapToBase64(bitmap)
                    if (base64 != null) {
                        viewModel.analyzeFoodImageArabic(base64)
                    } else {
                        viewModel.setScanError("خطأ في معالجة صورة الكاميرا وتحويلها.")
                    }
                } else {
                    viewModel.setScanError("لم يتم التقاط أي صورة بالكاميرا.")
                }
            } catch (e: Exception) {
                Log.e("FoodScannerScreen", "Camera process crash catch", e)
                viewModel.setScanError("عذراً، حدث خطأ أثناء معالجة صورة الكاميرا: ${e.localizedMessage}")
            }
        }
    )

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                try {
                    cameraLauncher.launch(null)
                } catch (e: Exception) {
                    Log.e("FoodScannerScreen", "Failed to launch camera after permission success", e)
                    viewModel.setScanError("فشل فتح الكاميرا المدمجة. يرجى محاولة استخدام المعرض لتحميل الصورة كبديل آمن.")
                }
            } else {
                viewModel.setScanError("تم رفض صلاحية استخدام الكاميرا. يرجى منح الصلاحية من الإعدادات أو استخدام خيار 'تحميل صورة' من المعرض.")
            }
        }
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            try {
                if (uri != null) {
                    val base64 = uriToBase64(context, uri)
                    if (base64 != null) {
                        viewModel.analyzeFoodImageArabic(base64)
                    } else {
                        viewModel.setScanError("عذراً، فشل تحويل وقراءة ملف الصورة المختار.")
                    }
                }
            } catch (e: Exception) {
                Log.e("FoodScannerScreen", "Gallery selection process crash catch", e)
                viewModel.setScanError("حدث خطأ أثناء تحميل الصورة: ${e.localizedMessage}")
            }
        }
    )

    PremiumBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            // --- Header Title (Arabic layout) ---
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(PremiumCoral.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = PremiumCoral,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "التحليل الذكي للوجبات",
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "التقط صورة لوجبتك لتقدير السعرات والقيم الغذائية فوراً بالذكاء الاصطناعي",
                        fontSize = 12.sp,
                        color = PremiumTextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // --- Camera & Photo Selection Options ---
            item {
                PremiumCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_selector_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "اختر طريقة إدخال صورة الوجبة:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Take Photo Button with Coral Gradient
                            Button(
                                onClick = {
                                    try {
                                        val permissionCheck = androidx.core.content.ContextCompat.checkSelfPermission(
                                            context,
                                            android.Manifest.permission.CAMERA
                                        )
                                        if (permissionCheck == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                            cameraLauncher.launch(null)
                                        } else {
                                            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                                        }
                                    } catch (e: Exception) {
                                        Log.e("FoodScannerScreen", "Take Photo Button launch failed", e)
                                        viewModel.setScanError("عذراً، فشل فتح الكاميرا أو طلب صلاحية الاستخدام. يمكنك استخدام خيار 'تحميل صورة' كبديل آمن.")
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                contentPadding = PaddingValues(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("take_photo_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(PremiumCoral, PremiumCoralLight)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhotoCamera,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "تصوير الوجبة",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Upload from Gallery Button
                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = PremiumCardBgSecondary),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, PremiumBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("upload_photo_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = PremiumCoralLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "تحميل صورة",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Loading Spinner / Animation ---
            if (isScanning) {
                item {
                    PremiumCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_loading_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = PremiumCoral,
                                strokeWidth = 4.dp,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = "جاري تحليل الوجبة بالذكاء الاصطناعي...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "يقوم نموذج Gemini بتقدير المكونات والسعرات الحرارية ونسب المغذيات بدقة.",
                                color = PremiumTextSecondary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // --- Error Alert ---
            if (scanError != null) {
                item {
                    PremiumCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_error_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = Color.Red,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = scanError ?: "",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // --- Results Container ---
            if (lastScannedFood != null && !isScanning) {
                item {
                    PremiumCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_results_container")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // Result Title Header (Arabic layout)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(PremiumProteinGreen.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = PremiumProteinGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "نتيجة تحليل الوجبة",
                                            fontSize = 11.sp,
                                            color = PremiumTextSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = lastScannedFood.title,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                }

                                // Calories primary metric in Coral
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PremiumCoral.copy(alpha = 0.12f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = lastScannedFood.primaryMetric,
                                        fontWeight = FontWeight.Black,
                                        color = PremiumCoral,
                                        fontSize = 15.sp
                                    )
                                }
                            }

                            HorizontalDivider(color = PremiumBorder)

                            // Macros Display Row
                            Text(
                                text = "العناصر الغذائية الكبرى:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArabicMacroBox(
                                    label = "الكربوهيدرات",
                                    value = lastScannedFood.carbs,
                                    color = PremiumCarbsYellow,
                                    icon = Icons.Default.Grain,
                                    modifier = Modifier.weight(1f)
                                )
                                ArabicMacroBox(
                                    label = "البروتين",
                                    value = lastScannedFood.protein,
                                    color = PremiumProteinGreen,
                                    icon = Icons.Default.FitnessCenter,
                                    modifier = Modifier.weight(1f)
                                )
                                ArabicMacroBox(
                                    label = "الدهون",
                                    value = lastScannedFood.fats,
                                    color = PremiumFatsRed,
                                    icon = Icons.Default.Opacity,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Coach Tip Card
                            if (lastScannedFood.coachTip.isNotEmpty()) {
                                PremiumCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = PremiumCardBgSecondary
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text("👩‍⚕️", fontSize = 22.sp)
                                        Column {
                                            Text(
                                                text = "نصيحة مدرب الصحة الذكي:",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PremiumCoral
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = lastScannedFood.coachTip,
                                                fontSize = 12.sp,
                                                color = Color.White,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (!isScanning) {
                // Default Empty state
                item {
                    PremiumCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = PremiumCardBg
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "🍽️",
                                fontSize = 48.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Text(
                                text = "لا توجد وجبة محللة حالياً",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "التقط صورة للوجبة أو اخترها من المعرض ليقوم الذكاء الاصطناعي بتحليلها فوراً.",
                                fontSize = 12.sp,
                                color = PremiumTextSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArabicMacroBox(
    label: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PremiumCardBg)
            .border(1.dp, PremiumBorder, RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = PremiumTextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value.ifEmpty { "0 غرام" },
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = color
            )
        }
    }
}

// Utility: convert Uri to base64
fun uriToBase64(context: Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream) ?: return null
        bitmapToBase64(bitmap)
    } catch (e: Exception) {
        Log.e("FoodScannerScreen", "Error converting uri to base64", e)
        null
    }
}

// Utility: convert Bitmap to base64
fun bitmapToBase64(bitmap: Bitmap): String? {
    return try {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        Log.e("FoodScannerScreen", "Error converting bitmap to base64", e)
        null
    }
}
