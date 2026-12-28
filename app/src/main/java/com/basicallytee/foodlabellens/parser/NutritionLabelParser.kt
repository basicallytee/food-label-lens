package com.basicallytee.foodlabellens.parser

import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.NutritionFacts

data class ParsedLabelResult(
    val suggestedName: String,
    val category: FoodCategory,
    val nutrition: NutritionFacts,
    val ingredientsRaw: String,
    val detectedAdditives: List<String>,
    val detectedFatSources: List<String>
)

/**
 * Pure-Kotlin Japanese & English nutrition label and ingredients parser.
 * Supports full-width Japanese characters, Japanese Food Labeling Act (食品表示法)
 * nutrition tables (栄養成分表示), `/` additive delimiters, and English nutrition facts.
 */
object NutritionLabelParser {

    private val knownAdditives = listOf(
        // Japanese common additives
        "亜硝酸Na", "亜硝酸ナトリウム", "発色剤", "リン酸塩", "保存料", "ソルビン酸",
        "着色料", "カラメル色素", "赤色", "黄色", "青色", "香料", "甘味料",
        "アスパルテーム", "スクラロース", "アセスルファムK", "ステビア",
        "調味料(アミノ酸", "アミノ酸等", "増粘多糖類", "増粘剤", "乳化剤",
        "酸化防止剤", "pH調整剤", "膨脹剤", "膨張剤", "イーストフード",
        "ショートニング", "マーガリン", "果糖ぶどう糖液糖", "異性化液糖",
        "加工デンプン", "加工でん粉", "トレハロース", "コチニール色素",
        "硝酸K", "エリソルビン酸Na",
        // English common additives
        "sodium nitrite", "sodium nitrate", "potassium sorbate", "sodium benzoate",
        "high fructose corn syrup", "hfcs", "aspartame", "sucralose", "acesulfame",
        "monosodium glutamate", "msg", "artificial flavor", "artificial color",
        "modified starch", "carrageenan", "xanthan gum", "guar gum", "emulsifier",
        "shortening", "margarine", "partially hydrogenated", "bht", "bha", "tbhq",
        "phosphate", "nitrite"
    )

    private val fatSourceKeywords = listOf(
        // Healthy unsaturated oils
        "オリーブオイル" to "Olive Oil (Unsaturated)",
        "オリーブ油" to "Olive Oil (Unsaturated)",
        "olive oil" to "Olive Oil (Unsaturated)",
        "えごま油" to "Perilla Oil (Omega-3)",
        "亜麻仁油" to "Flaxseed Oil (Omega-3)",
        "ごま油" to "Sesame Oil (Unsaturated)",
        "こめ油" to "Rice Bran Oil",
        "菜種油" to "Canola/Rapeseed Oil",
        "なたね油" to "Canola/Rapeseed Oil",
        "avocado oil" to "Avocado Oil (Unsaturated)",
        "fish oil" to "Fish Oil (Omega-3)",
        // Saturated / animal / tropical oils
        "パーム油" to "Palm Oil (High Saturated)",
        "palm oil" to "Palm Oil (High Saturated)",
        "ラード" to "Lard (Saturated Animal Fat)",
        "豚脂" to "Pork Fat / Lard (Saturated)",
        "牛脂" to "Beef Tallow (Saturated)",
        "バター" to "Butter (Saturated)",
        "butter" to "Butter (Saturated)",
        "ココナッツオイル" to "Coconut Oil (Saturated)",
        "植物油脂" to "Refined Vegetable Oil",
        "食用植物油脂" to "Refined Vegetable Oil",
        "vegetable oil" to "Refined Vegetable Oil",
        // Industrial / trans-risk fats
        "ショートニング" to "Shortening (Industrial/Trans Risk)",
        "shortening" to "Shortening (Industrial/Trans Risk)",
        "マーガリン" to "Margarine (Industrial/Trans Risk)",
        "margarine" to "Margarine (Industrial/Trans Risk)",
        "ファットスプレッド" to "Fat Spread (Industrial)",
        "partially hydrogenated" to "Partially Hydrogenated Oil (Trans Fat)"
    )

    fun parseTwoImages(frontOcrText: String, labelOcrText: String): ParsedLabelResult {
        val normalizedFront = normalizeText(frontOcrText)
        val normalizedLabel = normalizeText(labelOcrText)

        val productName = extractProductName(normalizedFront, normalizedLabel)
        val nutrition = parseNutritionFacts(normalizedLabel)
        val ingredientsRaw = extractIngredientsSection(normalizedLabel)
        val detectedAdditives = detectAdditives(ingredientsRaw)
        val detectedFatSources = detectFatSources(ingredientsRaw)
        val category = inferCategory("$productName $normalizedFront $ingredientsRaw")

        return ParsedLabelResult(
            suggestedName = productName,
            category = category,
            nutrition = nutrition,
            ingredientsRaw = ingredientsRaw,
            detectedAdditives = detectedAdditives,
            detectedFatSources = detectedFatSources
        )
    }

    /**
     * Converts Japanese full-width digits, punctuation, and spaces to standard ASCII
     * so regexes work consistently across Japanese and English OCR output.
     */
    fun normalizeText(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '０'..'９' -> sb.append((ch.code - '０'.code + '0'.code).toChar())
                in 'Ａ'..'Ｚ' -> sb.append((ch.code - 'Ａ'.code + 'A'.code).toChar())
                in 'ａ'..'ｚ' -> sb.append((ch.code - 'ａ'.code + 'a'.code).toChar())
                '．', '。' -> sb.append('.')
                '，', '、' -> sb.append(',')
                '：' -> sb.append(':')
                '（' -> sb.append('(')
                '）' -> sb.append(')')
                '／' -> sb.append('/')
                '　' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun extractProductName(frontText: String, labelText: String): String {
        val frontLines = frontText.lines()
            .map { it.trim() }
            .filter { it.length >= 2 }
            .filterNot { line ->
                line.matches(Regex("^[0-9.,gGmlMLkcalKCAL%¥円\\s/()-]+$")) ||
                    line.contains("栄養成分") ||
                    line.contains("賞味期限") ||
                    line.contains("消費期限")
            }

        if (frontLines.isNotEmpty()) {
            // Take up to 2 prominent lines from front package
            return frontLines.take(2).joinToString(" ").take(60)
        }

        // Fallback: look for 名称 in label text
        val nameMatch = Regex("(?:名称|品名)\\s*[:：]?\\s*([^\\n]+)").find(labelText)
        if (nameMatch != null) {
            return nameMatch.groupValues[1].trim().take(60)
        }

        return "Scanned Food Item"
    }

    fun parseNutritionFacts(normalizedText: String): NutritionFacts {
        val compact = normalizedText.replace("\r\n", "\n")

        val (servingGrams, servingLabel) = extractServingSize(compact)

        val calories = extractNumber(
            compact,
            listOf(
                "(?:エネルギー|熱量|カロリー|Energy|Calories)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(?:kcal|キロカロリー)?",
                "([0-9]+(?:\\.[0-9]+)?)\\s*kcal"
            )
        ) ?: 0.0

        val protein = extractNumber(
            compact,
            listOf(
                "(?:たんぱく質|タンパク質|蛋白質|Protein)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        ) ?: 0.0

        val fat = extractNumber(
            compact,
            listOf(
                "(?:脂質|Total\\s*Fat|Fat)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        ) ?: 0.0

        val saturatedFat = extractNumber(
            compact,
            listOf(
                "(?:飽和脂肪酸|Saturated\\s*Fat)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        )

        val transFat = extractNumber(
            compact,
            listOf(
                "(?:トランス脂肪酸|Trans\\s*Fat)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        )

        val carbs = extractNumber(
            compact,
            listOf(
                "(?:炭水化物|Total\\s*Carbohydrate|Carbohydrates?)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        ) ?: 0.0

        val sugar = extractNumber(
            compact,
            listOf(
                "(?:糖質|糖類|Total\\s*Sugars?|Sugars?)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        )

        val fiber = extractNumber(
            compact,
            listOf(
                "(?:食物繊維|Dietary\\s*Fib(?:er|re)|Fib(?:er|re))\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        )

        // Salt: prefer 食塩相当量 / Salt in g, otherwise convert ナトリウム / Sodium (mg) -> salt (g)
        val saltDirect = extractNumber(
            compact,
            listOf(
                "(?:食塩相当量|塩分|Salt)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*g?"
            )
        )
        val sodiumMg = extractNumber(
            compact,
            listOf(
                "(?:ナトリウム|Sodium)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*mg"
            )
        )
        val salt = saltDirect ?: sodiumMg?.let { (it * 2.54) / 1000.0 } ?: 0.0

        return NutritionFacts(
            servingSizeGrams = servingGrams,
            servingLabel = servingLabel,
            caloriesKcal = calories,
            proteinG = protein,
            fatG = fat,
            saturatedFatG = saturatedFat,
            transFatG = transFat,
            carbsG = carbs,
            sugarG = sugar,
            fiberG = fiber,
            saltG = salt
        )
    }

    private fun extractServingSize(text: String): Pair<Double, String> {
        // Matches: "1食(80g)当たり", "1枚(18g)あたり", "100g当たり", "100mlあたり", "per 100g", "Serving size 50g"
        val parenPattern = Regex(
            "(?:1[食枚個本袋パック切杯]\\s*\\(\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(?:g|ml)\\s*\\)|\\(\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(?:g|ml)\\s*\\)\\s*(?:当たり|あたり))",
            RegexOption.IGNORE_CASE
        )
        parenPattern.find(text)?.let { m ->
            val raw = m.groupValues[1].ifBlank { m.groupValues[2] }
            val g = raw.toDoubleOrNull()
            if (g != null && g > 0) return g to "${g.toInt()}g"
        }

        val perPattern = Regex(
            "(?:([0-9]+(?:\\.[0-9]+)?)\\s*(?:g|ml)\\s*(?:当たり|あたり)|(?:per|serving\\s*size)\\s*[:：]?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(?:g|ml))",
            RegexOption.IGNORE_CASE
        )
        perPattern.find(text)?.let { m ->
            val raw = m.groupValues[1].ifBlank { m.groupValues[2] }
            val g = raw.toDoubleOrNull()
            if (g != null && g > 0) return g to "${g.toInt()}g"
        }

        return 100.0 to "100g"
    }

    private fun extractNumber(text: String, patterns: List<String>): Double? {
        for (pattern in patterns) {
            val match = Regex(pattern, RegexOption.IGNORE_CASE).find(text)
            val value = match?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            if (value != null) return value
        }
        return null
    }

    fun extractIngredientsSection(normalizedText: String): String {
        val jpMatch = Regex(
            "(?:原材料名|原材料|Ingredients)\\s*[:：]?\\s*([\\s\\S]{3,600})",
            RegexOption.IGNORE_CASE
        ).find(normalizedText)

        if (jpMatch != null) {
            val raw = jpMatch.groupValues[1]
            // Stop before typical trailing metadata headers
            val stopMarkers = listOf("内容量", "賞味期限", "消費期限", "保存方法", "製造者", "販売者", "栄養成分表示", "Nutrition Facts")
            var endIdx = raw.length
            for (marker in stopMarkers) {
                val idx = raw.indexOf(marker, ignoreCase = true)
                if (idx in 1 until endIdx) {
                    endIdx = idx
                }
            }
            return raw.substring(0, endIdx).replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        }

        return ""
    }

    fun detectAdditives(ingredientsRaw: String): List<String> {
        if (ingredientsRaw.isBlank()) return emptyList()
        val found = LinkedHashSet<String>()

        // 1. Japanese Food Labeling Act: everything after '/' is legally declared additives!
        val slashIndex = ingredientsRaw.indexOf('/')
        if (slashIndex != -1 && slashIndex < ingredientsRaw.length - 1) {
            val additivePart = ingredientsRaw.substring(slashIndex + 1)
            additivePart.split(",", "・", " ")
                .map { it.trim() }
                .filter { it.length >= 2 && !it.startsWith("(一部に") && !it.startsWith("一部に") }
                .forEach { found.add(it) }
        }

        // 2. Also scan full ingredients string for known Japanese & English additives
        val lower = ingredientsRaw.lowercase()
        for (additive in knownAdditives) {
            if (lower.contains(additive.lowercase())) {
                found.add(additive)
            }
        }

        return found.toList()
    }

    fun detectFatSources(ingredientsRaw: String): List<String> {
        if (ingredientsRaw.isBlank()) return emptyList()
        val lower = ingredientsRaw.lowercase()
        val found = LinkedHashSet<String>()
        for ((keyword, label) in fatSourceKeywords) {
            if (lower.contains(keyword.lowercase())) {
                found.add(label)
            }
        }
        return found.toList()
    }

    fun inferCategory(combinedText: String): FoodCategory {
        val lower = combinedText.lowercase()
        return when {
            listOf("ハム", "ロースハム", "ベーコン", "ソーセージ", "ウインナー", "サラミ", "ham", "bacon", "sausage", "deli")
                .any { lower.contains(it) } -> FoodCategory.HAM_DELI

            listOf("スパゲッティ", "スパゲティ", "パスタ", "マカロニ", "ペンネ", "うどん", "そば", "ラーメン", "そうめん", "spaghetti", "pasta", "noodle", "macaroni", "penne")
                .any { lower.contains(it) } -> FoodCategory.PASTA_NOODLES

            listOf("食パン", "パン", "バゲット", "クロワッサン", "ベーグル", "bread", "toast", "bagel", "bakery")
                .any { lower.contains(it) } -> FoodCategory.BREAD_BAKERY

            listOf("牛乳", "ミルク", "ヨーグルト", "チーズ", "バター", "卵", "たまご", "milk", "yogurt", "cheese", "egg")
                .any { lower.contains(it) } -> FoodCategory.DAIRY_EGGS

            listOf("豆腐", "納豆", "豆乳", "厚揚げ", "油揚げ", "おから", "tofu", "natto", "soy")
                .any { lower.contains(it) } -> FoodCategory.TOFU_SOY

            listOf("鶏むね", "鶏もも", "ささみ", "豚肉", "牛肉", "鮭", "サバ", "ツナ", "チキン", "chicken", "beef", "pork", "salmon", "tuna", "fish")
                .any { lower.contains(it) } -> FoodCategory.MEAT_FISH

            listOf("ポテトチップス", "チョコ", "クッキー", "ビスケット", "スナック", "せんべい", "アイス", "chips", "chocolate", "cookie", "snack", "candy")
                .any { lower.contains(it) } -> FoodCategory.SNACKS_SWEETS

            listOf("お茶", "コーヒー", "ジュース", "炭酸", "コーラ", "紅茶", "tea", "coffee", "juice", "soda", "drink")
                .any { lower.contains(it) } -> FoodCategory.BEVERAGES

            listOf("醤油", "しょうゆ", "味噌", "みそ", "ソース", "マヨネーズ", "ケチャップ", "ドレッシング", "つゆ", "sauce", "mayo", "ketchup", "dressing", "miso")
                .any { lower.contains(it) } -> FoodCategory.SAUCES_CONDIMENTS

            listOf("サラダ", "野菜", "トマト", "ブロッコリー", "りんご", "バナナ", "salad", "vegetable", "fruit")
                .any { lower.contains(it) } -> FoodCategory.PRODUCE

            else -> FoodCategory.GENERAL
        }
    }
}
