package com.antigravity.budget.ocr

import com.antigravity.budget.model.SpendCategory

object ItemCategorizer {

    private val eatingOutMerchantKeywords = listOf(
        "cafe", "coffee", "espresso", "bistro", "restaurant", "restoran", "kopitiam",
        "mamak", "dining", "kitchen", "grill", "bbq", "steakhouse", "sushi", "ramen",
        "noodle house", "burger", "pizza", "pizzeria", "bakery", "starbucks", "mcdonald",
        "kfc", "subway", "nando", "grabfood", "foodpanda", "kantin", "hawker", "stall",
        "warung", "deli", "eatery", "tavern", "brunch", "diner"
    )

    private val eatingOutItemKeywords = listOf(
        "set meal", "combo", "dine in", "takeaway", "take away", "service charge",
        "svc chg", "table", "latte", "cappuccino", "americano", "flat white", "bento",
        "laksa", "nasi lemak", "char kway teow", "pad thai", "pho", "pizza", "burger",
        "fries", "pasta bowl", "ramen", "sushi", "sashimi", "brunch"
    )

    private val categoryRules: List<Pair<SpendCategory, List<String>>> = listOf(
        SpendCategory.BEVERAGES to listOf(
            "milk", "oat milk", "soy milk", "almond milk", "fresh milk", "soda", "cola",
            "coke", "pepsi", "sprite", "7up", "fanta", "juice", "orange juice", "apple juice",
            "coffee", "tea", "green tea", "matcha", "milo", "horlicks", "water", "mineral",
            "sparkling", "kombucha", "yogurt drink", "yakult", "beer", "wine", "cider",
            "smoothie", "isotonic", "100plus", "red bull", "espresso", "beverage", "drink"
        ),
        SpendCategory.SNACKS to listOf(
            "ice cream", "gelato", "sorbet", "chocolate", "choco", "chips", "crisps",
            "pringles", "lays", "doritos", "biscuit", "cookie", "oreo", "cracker",
            "candy", "gummy", "lollipop", "popcorn", "cake", "pastry", "donut", "doughnut",
            "muffin", "croissant", "wafer", "pretzel", "nuts", "almond", "cashew", "pistachio",
            "peanut", "snack", "granola bar", "protein bar", "brownie", "pudding", "jelly",
            "sandwich", "finger", "tart", "keropok", "muruku", "kacang",
            "julie", "munchy", "hup seng", "jacob", "lexus", "oat krunch", "mamee",
            "mister potato", "twisties", "super ring", "cheezels", "apollo", "pocky",
            "kit kat", "kitkat", "cadbury", "kinder", "ferrero", "nabati", "khong guan"
        ),
        SpendCategory.FRESH_GROCERIES to listOf(
            "chicken", "ayam", "breast", "thigh", "wing", "drumstick", "beef", "daging",
            "wagyu", "sirloin", "ribeye", "steak", "minced", "ground beef", "pork", "bacon",
            "ham", "sausage", "lamb", "mutton", "duck", "turkey", "salmon", "tuna", "cod",
            "tilapia", "mackerel", "fish", "ikan", "prawn", "shrimp", "udang", "crab",
            "lobster", "squid", "sotong", "calamari", "clam", "mussel", "seafood", "fillet",
            "egg", "eggs", "tofu", "tempeh", "fresh meat", "butcher"
        ),
        SpendCategory.VEGETABLES to listOf(
            "spinach", "broccoli", "carrot", "onion", "red onion", "garlic", "tomato",
            "cherry tomato", "lettuce", "romaine", "cabbage", "potato", "sweet potato",
            "mushroom", "shiitake", "enoki", "chili", "chilli", "pepper", "capsicum",
            "bell pepper", "cucumber", "zucchini", "eggplant", "brinjal", "bok choy",
            "pak choi", "kangkung", "kale", "celery", "corn", "peas", "green bean",
            "asparagus", "cauliflower", "ginger", "scallion", "spring onion", "cilantro",
            "coriander", "parsley", "basil", "brussels sprout", "sprout", "veggie",
            "vegetable", "salad"
        ),
        SpendCategory.FRUITS to listOf(
            "apple", "fuji", "gala", "banana", "orange", "mandarin", "tangerine",
            "grape", "mango", "strawberry", "blueberry", "raspberry", "blackberry",
            "berry", "avocado", "watermelon", "melon", "honeydew", "papaya", "pineapple",
            "lemon", "lime", "pear", "peach", "plum", "kiwi", "durian", "rambutan",
            "lychee", "dragon fruit", "dragonfruit", "guava", "cherry", "pomegranate",
            "coconut", "fig", "fruit"
        ),
        SpendCategory.DRY_PANTRY to listOf(
            "rice", "beras", "basmati", "jasmine rice", "pasta", "spaghetti", "penne", "macaroni",
            "noodle", "ramen pack", "instant noodle", "flour", "sugar", "brown sugar",
            "salt", "peppercorn", "oil", "olive oil", "cooking oil", "sesame oil",
            "soy sauce", "kicap", "ketchup", "mayo", "mayonnaise", "mustard", "vinegar", "honey",
            "jam", "peanut butter", "oats", "oatmeal", "cereal", "cornflakes", "bread",
            "loaf", "toast", "bagel", "tortilla", "wrap", "canned", "tin", "beans",
            "chickpea", "lentil", "spice", "curry", "turmeric", "paprika", "pasta sauce",
            "tomato paste", "stock", "broth", "butter", "cheese", "yogurt", "cream",
            "santan", "sardine", "sos cili", "sos tiram",
            "maggi", "indomie", "mi sedap", "cintan", "ayam brand", "adabi", "babas",
            "kimball", "lingham", "kipas udang", "faiza", "cap rambutan", "gardenia",
            "massimo", "mighty white", "planta", "anchor", "lurpak", "burro", "emborg",
            "knorr", "ajinomoto", "lee kum kee", "kikkoman", "prego", "san remo", "barilla",
            "quaker", "nestum", "koko krunch", "honey stars", "kara"
        )
    )

    fun isEatingOutMerchant(merchantName: String): Boolean {
        val normalized = merchantName.lowercase()
        return eatingOutMerchantKeywords.any { normalized.contains(it) }
    }

    fun categorize(itemName: String, merchantName: String = ""): SpendCategory {
        val normalizedItem = itemName.lowercase()

        if (isEatingOutMerchant(merchantName)) {
            return SpendCategory.EATING_OUT
        }

        if (eatingOutItemKeywords.any { normalizedItem.contains(it) }) {
            return SpendCategory.EATING_OUT
        }

        for ((category, keywords) in categoryRules) {
            if (keywords.any { containsKeyword(normalizedItem, it) }) {
                return category
            }
        }

        return SpendCategory.OTHER
    }

    private fun containsKeyword(text: String, keyword: String): Boolean {
        if (keyword.contains(" ")) {
            return text.contains(keyword)
        }
        val regex = Regex("\\b${Regex.escape(keyword)}s?\\b")
        return regex.containsMatchIn(text)
    }
}
