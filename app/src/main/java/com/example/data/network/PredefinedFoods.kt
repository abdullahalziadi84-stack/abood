package com.example.data.network

object PredefinedFoods {
    data class FoodPreset(
        val id: String,
        val nameEn: String,
        val nameAr: String,
        val descriptionEn: String,
        val descriptionAr: String,
        val calorieEstimation: String,
        val imageBase64: String, // Mini base64 representing the item
        val emoji: String
    )

    // Curated nutritious templates
    val presets = listOf(
        FoodPreset(
            id = "salmon_bowl",
            nameEn = "Guacamole Salmon Bowl",
            nameAr = "وعاء السلمون المشوي مع الجواكامولي",
            descriptionEn = "Seared salmon fillet over a bed of quinoa, topped with fresh avocado guacamole, cherry tomatoes, and baby spinach.",
            descriptionAr = "شريحة سلمون مشوية فوق الكينوا، مغطاة بالجواكامولي الطازج والطماطم الكرزية والسبانخ الصغيرة.",
            calorieEstimation = "approx. 620 kcal",
            emoji = "🥗",
            // Tiny green/coral 4x4 PNG
            imageBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAADklEQVR42mP8r6f3nwEJAAL1Av6vun3FAAAAAElFTkSuQmCC"
        ),
        FoodPreset(
            id = "kebab_hummus",
            nameEn = "Arabic Kebab & Hummus",
            nameAr = "كباب لحم مشوي مع الحمص",
            descriptionEn = "Tender grilled lean beef seekh kebabs served with a scoop of creamy olive oil hummus, pickled cucumbers, and whole wheat pita.",
            descriptionAr = "كباب لحم بقري مشوي يقدم مع حمص كريمي بزيت الزيتون والمخللات والخبز البر.",
            calorieEstimation = "approx. 510 kcal",
            emoji = "🍢",
            // Tiny beige/orange 4x4 PNG
            imageBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAADklEQVR42mP8z8DwnwEJAALrAv6xXgqfAAAAAElFTkSuQmCC"
        ),
        FoodPreset(
            id = "avocado_toast",
            nameEn = "Smart Protein Egg Toast",
            nameAr = "توست الأفوكادو والبيض الغني بالبروتين",
            descriptionEn = "Two poached eggs on multi-seed toast, layer of mashed avocado, sprinkled with red chili flakes and pumpkin seeds.",
            descriptionAr = "بيضتان مسلوقتان على خبز الحبوب الطازج، مغطى بطبقة من الأفوكادو المهروس وبذور اليقطين ورقائق الفلفل الحار.",
            calorieEstimation = "approx. 380 kcal",
            emoji = "🥑",
            // Tiny yellow/gold 4x4 PNG
            imageBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAADklEQVR42mP8f8LgnwEJAALoAv7vkn2/AAAAAElFTkSuQmCC"
        ),
        FoodPreset(
            id = "dessert_pancakes",
            nameEn = "Strawberry Protein Pancakes",
            nameAr = "بان كيك الشوفان الطازج بالفراولة",
            descriptionEn = "Oatmeal protein pancakes topped with organic fresh strawberries, blueberries, and a drizzle of honey.",
            descriptionAr = "بان كيك شوفان طازج مع فراولة طبيعية وتوت بري ورشة من عسل النحل النقي.",
            calorieEstimation = "approx. 430 kcal",
            emoji = "🥞",
            // Tiny reddish 4x4 PNG
            imageBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAADklEQVR42mO8VcnwnwEJAAL+Av6m994hAAAAAElFTkSuQmCC"
        )
    )
}
