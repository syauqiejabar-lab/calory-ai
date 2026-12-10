package com.calory.app.local

/** Typical nutrition for one serving of a food or dish. */
data class NutritionInfo(
    val name: String,
    val serving: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    /** true when the numbers come from a rough category guess rather than a known dish. */
    val estimated: Boolean = false,
)

/**
 * A small offline nutrition table. Values are typical single servings and are approximate:
 * the user can always edit them before logging.
 *
 * Row format: name | extra names (;-separated) | serving | kcal | protein g | carbs g | fat g
 */
object NutritionDb {
    private const val TABLE = """
apple||1 medium (180 g)|95|0.5|25|0.3
banana||1 medium (120 g)|105|1.3|27|0.4
orange|mandarin;tangerine|1 medium (130 g)|62|1.2|15|0.2
grapes||1 cup (150 g)|104|1.1|27|0.2
strawberry|strawberries|1 cup (150 g)|48|1|11.5|0.5
blueberry|blueberries|1 cup (150 g)|85|1.1|21|0.5
watermelon||2 cups (300 g)|90|1.8|23|0.5
mango||1 cup (165 g)|99|1.4|25|0.6
pineapple||1 cup (165 g)|82|0.9|22|0.2
papaya||1 cup (145 g)|62|0.7|16|0.4
durian||1 cup (240 g)|357|3.6|66|13
fruit salad|fruit cup;mixed fruit|1 bowl (200 g)|110|1.2|28|0.4
avocado||1/2 fruit (100 g)|160|2|8.5|14.7
avocado toast||1 slice|260|7|25|15
green salad|garden salad;salad|1 bowl (150 g)|120|3|10|8
caesar salad||1 bowl (250 g)|360|10|14|30
greek salad||1 bowl (250 g)|260|7|12|21
potato salad||1 cup (250 g)|360|7|28|21
coleslaw||1 cup (120 g)|190|1.5|14|15
caprese salad|caprese|1 plate (200 g)|340|17|6|27
white rice|steamed rice;rice;plain rice|1 bowl (200 g)|260|5.4|57|0.6
brown rice||1 bowl (200 g)|245|5.5|51|2
fried rice|chinese fried rice;egg fried rice|1 plate (350 g)|590|16|80|22
nasi goreng||1 plate (350 g)|640|20|78|27
nasi lemak||1 plate|650|18|75|31
hainanese chicken rice|chicken rice|1 plate|600|30|75|20
biryani|chicken biryani;nasi briyani|1 plate (400 g)|700|30|85|25
paella||1 plate (350 g)|560|28|65|19
risotto||1 plate (300 g)|480|12|60|20
congee|rice porridge;porridge;jook|1 bowl (400 g)|250|10|40|5
sushi|sushi roll;maki;nigiri|8 pieces|350|14|60|6
sashimi||8 pieces (150 g)|200|32|0|7
onigiri|rice ball|1 piece|180|4|38|1
bibimbap||1 bowl|560|22|80|16
poke|poke bowl|1 bowl|550|30|60|20
ramen|tonkotsu ramen;shoyu ramen;miso ramen|1 bowl|550|22|65|22
pho|pho bo;beef pho|1 bowl|450|30|55|10
laksa|curry laksa|1 bowl|600|22|55|33
char kway teow||1 plate|740|23|76|38
pad thai||1 plate (350 g)|630|25|80|23
mee goreng|mi goreng|1 plate|610|18|78|25
hokkien mee||1 plate|620|25|70|26
wonton noodles|wanton mee|1 bowl|480|22|62|15
lo mein|chow mein;fried noodles;yakisoba|1 plate (300 g)|520|17|70|19
udon||1 bowl|400|14|70|5
soba||1 bowl|380|16|70|3
spaghetti bolognese|bolognese;spaghetti|1 plate (350 g)|620|30|75|20
spaghetti carbonara|carbonara|1 plate (300 g)|700|28|72|33
lasagna|lasagne|1 piece (300 g)|570|32|45|29
macaroni and cheese|mac and cheese|1 cup (250 g)|500|19|50|25
pasta|penne;fettuccine;linguine;macaroni|1 plate (300 g)|550|18|80|16
fettuccine alfredo|alfredo|1 plate (300 g)|800|25|80|43
ravioli||1 plate (250 g)|450|18|55|17
gnocchi||1 plate (250 g)|430|10|70|12
pizza|margherita pizza;cheese pizza|2 slices|570|24|70|21
pepperoni pizza||2 slices|620|26|68|28
hamburger|burger;cheeseburger|1 burger|550|30|40|30
hot dog||1 hot dog|300|11|25|17
sandwich|sub;club sandwich|1 sandwich|420|22|40|19
grilled cheese sandwich|grilled cheese|1 sandwich|440|17|34|26
blt|blt sandwich|1 sandwich|500|17|35|32
taco|tacos|2 tacos|420|20|36|21
burrito||1 burrito|700|32|80|26
quesadilla||1 quesadilla|530|25|40|30
nachos||1 plate|570|16|55|33
falafel||5 pieces|330|13|32|18
shawarma|kebab;doner kebab;gyro|1 wrap|650|35|55|30
hummus||1/4 cup (60 g)|160|5|14|10
fried chicken|chicken wings;buffalo wings;wings|3 pieces|600|45|20|38
grilled chicken|chicken breast;roast chicken|1 breast (170 g)|280|53|0|6
chicken curry|curry chicken|1 serving (300 g)|420|30|12|28
butter chicken|chicken tikka masala;tikka masala|1 serving (300 g)|490|33|14|33
satay|chicken satay;sate|10 sticks with sauce|500|35|20|30
teriyaki chicken|chicken teriyaki|1 plate with rice|650|38|85|14
steak|beef steak;sirloin;ribeye;filet mignon|1 steak (250 g)|620|60|0|42
roast beef||150 g|300|40|0|15
beef stew|stew|1 bowl (350 g)|380|28|25|18
rendang|beef rendang|1 serving (200 g)|470|35|8|34
meatballs|meatball|5 meatballs|380|24|12|26
pork chop||1 chop (200 g)|420|45|0|26
bacon||3 slices|130|9|0.4|10
sausage|sausages|2 sausages|380|16|3|33
ribs|pork ribs;barbecue ribs;spare ribs|1/2 rack|650|45|15|45
bak kut teh||1 bowl|400|35|5|26
char siu|bbq pork|150 g|380|30|20|20
dumplings|dumpling;gyoza;jiaozi;potstickers;xiao long bao;wonton|8 pieces|400|17|44|17
spring rolls|spring roll;egg roll|3 rolls|380|9|40|20
dim sum|siu mai;shumai;har gow|4 pieces|250|12|25|11
bao|baozi;steamed bun;char siu bao|2 buns|380|14|58|10
roti prata|roti canai;paratha|2 pieces with curry|560|12|60|30
naan|naan bread|1 piece|260|9|45|5
dal|dhal;lentil curry|1 bowl (250 g)|300|15|40|9
samosa|samosas|2 pieces|510|8|48|32
fish and chips||1 serving|840|35|85|40
grilled fish|baked fish;fish fillet;salmon;grilled salmon|1 fillet (170 g)|350|38|0|21
fish curry||1 serving (300 g)|380|28|12|24
shrimp|prawns;prawn;grilled shrimp|150 g|170|35|1|2.5
fried shrimp|tempura;prawn tempura|6 pieces|420|18|30|25
fish ball|fish balls|8 pieces|160|12|14|5
crab|chili crab;chilli crab|1 serving|480|35|20|28
mussels||1 bowl (300 g)|350|36|12|14
oysters|oyster|6 oysters|100|10|5|3
calamari|fried calamari;squid|1 plate|450|20|35|25
lobster||1 lobster tail|200|35|1|5
scrambled eggs|eggs|2 eggs|200|14|2|15
fried egg|sunny side up|2 eggs|180|12.5|1|14
boiled egg|hard boiled egg;egg|2 eggs|155|12.6|1.1|10.6
omelette|omelet|2-egg omelette|300|19|3|23
eggs benedict||2 halves|700|30|35|48
tofu|bean curd|150 g|120|13|3|7
mapo tofu||1 serving|380|20|10|29
tamagoyaki|japanese omelette|4 pieces|180|11|6|12
pancakes|pancake;hotcakes|3 pancakes with syrup|520|10|90|14
waffles|waffle|2 waffles with syrup|550|12|80|20
french toast||2 slices|450|14|50|21
oatmeal|porridge oats;oats|1 bowl (250 g)|250|8|45|5
granola||1/2 cup with milk|330|9|50|11
cereal|cornflakes|1 bowl with milk|250|8|45|4
yogurt|yoghurt|1 cup (200 g)|150|8.5|17|5
bagel||1 bagel with cream cheese|430|14|60|15
croissant||1 croissant|270|5|31|14
muffin|blueberry muffin|1 muffin|420|6|58|18
toast|bread;white bread|2 slices with butter|270|7|30|13
kaya toast||2 slices|350|6|40|18
garlic bread||2 slices|350|7|38|19
french fries|fries;chips|medium (120 g)|365|4|48|17
mashed potatoes|mashed potato|1 cup (210 g)|240|4|35|9
baked potato|jacket potato|1 potato with toppings|360|9|50|14
hash browns|hash brown|1 cup (150 g)|320|3|35|20
onion rings||8 rings|410|5|45|23
corn|corn on the cob|1 ear|155|5|34|2
soup|vegetable soup|1 bowl (300 g)|160|5|25|4
tomato soup||1 bowl (300 g)|170|4|28|5
chicken noodle soup|chicken soup|1 bowl (350 g)|190|12|20|6
miso soup||1 bowl|60|4|7|2
clam chowder|chowder|1 bowl (300 g)|380|14|30|22
pumpkin soup||1 bowl (300 g)|220|4|28|11
french onion soup|onion soup|1 bowl|370|15|35|18
tom yum|tom yum goong|1 bowl|200|20|10|8
hot and sour soup||1 bowl|160|9|15|7
stir fry vegetables|stir fried vegetables;vegetables;mixed vegetables|1 plate (200 g)|180|5|18|10
broccoli||1 cup (90 g)|30|2.5|6|0.3
edamame||1 cup (155 g)|190|17|14|8
curry|vegetable curry|1 serving (300 g)|380|10|30|24
green curry|thai green curry|1 serving (300 g)|450|25|15|33
cake|sponge cake|1 slice|380|5|55|16
chocolate cake||1 slice|430|5|60|20
cheesecake||1 slice|400|7|32|28
carrot cake||1 slice|420|5|50|23
cupcake||1 cupcake|300|3|45|13
brownie|brownies|1 brownie|230|3|36|10
cookie|cookies;chocolate chip cookie|2 cookies|200|2.5|28|10
donut|doughnut;donuts|1 donut|260|3|31|14
ice cream|gelato|2 scoops|270|4.6|31|14
apple pie|pie|1 slice|410|4|58|19
tiramisu||1 slice|450|7|40|28
creme brulee||1 ramekin|350|5|30|23
macarons|macaron|3 pieces|210|3|28|9
mochi||2 pieces|200|2|46|0.5
chocolate|chocolate bar|1 bar (45 g)|235|3|26|13
pudding|custard|1 cup|260|6|40|8
churros|churro|3 churros|340|4|42|17
chendol|cendol|1 bowl|380|3|60|15
ice kachang|ais kacang|1 bowl|300|3|65|3
kaya|kaya jam|2 tbsp|120|1|18|5
coffee|black coffee;americano;espresso|1 cup|5|0.3|0|0
latte|cappuccino;flat white;kopi|1 cup (350 ml)|190|10|18|7
milk tea|bubble tea;boba;teh tarik|1 cup (500 ml)|350|3|60|10
tea|green tea|1 cup|2|0|0.5|0
orange juice|juice|1 glass (250 ml)|110|1.7|26|0.5
smoothie||1 glass (350 ml)|250|5|50|3
milkshake||1 glass (350 ml)|450|10|60|18
soda|cola;soft drink|1 can (330 ml)|140|0|39|0
beer||1 bottle (330 ml)|150|1.6|13|0
wine|red wine;white wine|1 glass (150 ml)|125|0.1|4|0
milk||1 glass (250 ml)|150|8|12|8
cheese|cheddar|30 g|120|7|0.4|10
cheese plate|charcuterie|1 plate|550|28|10|44
nuts|almonds;peanuts;cashews;mixed nuts|1 handful (30 g)|175|6|6|15
popcorn||3 cups|110|3|22|1.3
potato chips|crisps|1 bag (40 g)|215|2.6|21|14
granola bar|protein bar;cereal bar|1 bar|200|8|25|8
"""

    private val entries: List<Pair<List<String>, NutritionInfo>> by lazy {
        TABLE.trim().lines().filter { it.isNotBlank() }.map { line ->
            val p = line.split("|")
            val names = listOf(p[0]) + p[1].split(";").filter { it.isNotBlank() }
            names.map { normalize(it) } to NutritionInfo(
                name = p[0].replaceFirstChar { it.uppercase() },
                serving = p[2],
                calories = p[3].toInt(),
                proteinG = p[4].toDouble(),
                carbsG = p[5].toDouble(),
                fatG = p[6].toDouble(),
            )
        }
    }

    /** All foods, for the manual search list. */
    val all: List<NutritionInfo> get() = entries.map { it.second }

    fun search(query: String, limit: Int = 20): List<NutritionInfo> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        return entries
            .mapNotNull { (names, info) ->
                val score = names.maxOf { n ->
                    when {
                        n == q -> 3
                        n.startsWith(q) -> 2
                        n.contains(q) -> 1
                        else -> 0
                    }
                }
                if (score > 0) score to info else null
            }
            .sortedByDescending { it.first }
            .take(limit)
            .map { it.second }
    }

    /**
     * Finds nutrition for a label from the image model. Tries an exact name, then the closest
     * dish by shared words, then a rough guess from words like "cake" or "soup".
     */
    fun lookup(label: String): NutritionInfo {
        val q = normalize(label)
        entries.firstOrNull { (names, _) -> q in names }?.let { return it.second.copy(name = pretty(label)) }

        val qWords = q.split(" ").filter { it.length > 2 }.toSet()
        if (qWords.isNotEmpty()) {
            val best = entries.map { (names, info) ->
                val s = names.maxOf { n ->
                    val nWords = n.split(" ").toSet()
                    val shared = qWords.intersect(nWords).size
                    if (shared == 0) 0.0 else shared.toDouble() / (nWords.size + qWords.size - shared)
                }
                s to info
            }.maxByOrNull { it.first }
            if (best != null && best.first >= 0.5) {
                return best.second.copy(name = pretty(label))
            }
        }
        return categoryGuess(q).copy(name = pretty(label), estimated = true)
    }

    private val categories = listOf(
        listOf("salad", "salata", "ensalada", "insalata", "salade", "som tam", "rojak", "gado") to Triple(180, "1 bowl", doubleArrayOf(5.0, 12.0, 12.0)),
        listOf("soup", "broth", "chowder", "bisque", "zuppa", "minestra", "minestrone", "sopa", "soupe", "suppe", "potage", "consomme", "caldo", "soto", "tom ", "guk", "jjigae", "tang", "shorba", "chorba", "borscht", "stew", "ragout", "goulash", "gulyas", "potaje", "cocido", "puchero") to Triple(220, "1 bowl", doubleArrayOf(10.0, 22.0, 9.0)),
        listOf("cake", "torte", "torta", "gateau", "kuchen", "taart", "bolo", "kek", "kuih", "kueh", "kue", "khanom", "mochi", "dango", "baklava", "halwa", "halva", "ladoo", "laddu", "barfi") to Triple(380, "1 slice", doubleArrayOf(5.0, 52.0, 17.0)),
        listOf("cookie", "biscuit", "biscotti", "galleta", "keks", "koekje", "ghoriba", "macaroon") to Triple(200, "2 pieces", doubleArrayOf(2.5, 28.0, 10.0)),
        listOf("pie", "tart", "tarte", "pastry", "strudel", "pita", "pastel", "empanada", "pastizz", "börek", "borek", "burek", "quiche", "galette", "croquette", "kroket", "turnover", "pithivier") to Triple(380, "1 slice", doubleArrayOf(5.0, 48.0, 19.0)),
        listOf("pudding", "custard", "mousse", "jelly") to Triple(250, "1 cup", doubleArrayOf(5.0, 38.0, 9.0)),
        listOf("ice", "sorbet", "gelato", "frozen") to Triple(250, "1 cup", doubleArrayOf(4.0, 32.0, 12.0)),
        listOf("bread", "bun", "roll", "loaf", "flatbread", "pan ", "pane", "pain", "brot", "pao", "focaccia", "ciabatta", "roti", "chapati", "paratha", "naan", "injera", "arepa", "tortilla", "pretzel", "brioche", "scone") to Triple(260, "2 pieces", doubleArrayOf(8.0, 46.0, 5.0)),
        listOf("sandwich", "burger", "wrap", "sub") to Triple(450, "1 piece", doubleArrayOf(22.0, 40.0, 22.0)),
        listOf("noodle", "noodles", "mee", "mein", "mian", "mie", "pasta", "spaghetti", "fideos", "tagliatelle", "pappardelle", "orecchiette", "trofie", "bigoli", "pici", "fusilli", "rigatoni", "tortellini", "agnolotti", "pansit", "pancit", "kuay", "kway", "guay", "japchae", "naengmyeon", "khao soi") to Triple(520, "1 plate", doubleArrayOf(18.0, 72.0, 18.0)),
        listOf("rice", "nasi", "riso", "arroz", "khao", "chahan", "pilaf", "pilau", "plov", "risotto", "biryani", "pulao", "jollof", "bap", "gohan", "don", "donburi", "jambalaya", "paella", "lontong", "ketupat", "tuwo") to Triple(500, "1 plate", doubleArrayOf(15.0, 75.0, 15.0)),
        listOf("curry", "masala", "korma", "kari", "gulai", "kaeng", "gaeng", "vindaloo", "rendang", "sambal", "tikka", "dal", "dhal", "sabzi", "paneer") to Triple(450, "1 serving", doubleArrayOf(22.0, 20.0, 30.0)),
        listOf("dumpling", "dumplings", "bao", "wonton", "gyoza", "jiaozi", "mandu", "momo", "pierogi", "pelmeni", "khinkali", "manti", "ravioli", "knodel", "knödel", "gnocchi", "siomay", "siu mai") to Triple(380, "1 serving", doubleArrayOf(16.0, 44.0, 15.0)),
        listOf("fried", "fritter", "fritters", "tempura", "goreng", "frito", "frita", "fritto", "beignet", "pakora", "bhaji", "vada", "katsu", "karaage", "tod", "chips") to Triple(420, "1 serving", doubleArrayOf(14.0, 35.0, 25.0)),
        listOf("chicken", "pollo", "poulet", "frango", "ayam", "gai", "kai", "huhn", "hähnchen", "dak", "tori", "yakitori", "coq", "kip") to Triple(380, "1 serving", doubleArrayOf(35.0, 10.0, 21.0)),
        listOf("beef", "steak", "lamb", "mutton", "veal", "carne", "boeuf", "rind", "daging", "sapi", "kambing", "bulgogi", "galbi", "asado", "kofta", "kebab", "kabob", "burger", "meat", "agneau", "cordero", "manzo", "vitello", "brisket") to Triple(450, "1 serving", doubleArrayOf(38.0, 8.0, 29.0)),
        listOf("pork", "ham", "sausage", "bacon", "cerdo", "porco", "maiale", "porc", "babi", "moo", "schwein", "chorizo", "salami", "prosciutto", "jamon", "wurst", "bratwurst", "lechon", "carnitas", "tonkatsu", "samgyeopsal", "pancetta") to Triple(420, "1 serving", doubleArrayOf(30.0, 8.0, 29.0)),
        listOf("fish", "salmon", "tuna", "cod", "shrimp", "prawn", "crab", "squid", "clam", "seafood", "pescado", "peixe", "pesce", "poisson", "ikan", "pla ", "fisch", "bacalao", "baccala", "gamberi", "camaron", "udang", "goong", "kung", "cozze", "mussel", "octopus", "pulpo", "polpo", "anchovy", "sardine", "herring", "eel", "unagi", "ceviche", "aguachile", "lobster", "scallop", "oyster") to
            Triple(320, "1 serving", doubleArrayOf(30.0, 10.0, 16.0)),
        listOf("egg", "eggs", "omelette", "omelet", "frittata", "huevo", "huevos", "uovo", "uova", "oeuf", "oeufs", "telur", "khai", "tamago", "gyeran", "tortilla de patatas", "shakshuka") to Triple(250, "1 serving", doubleArrayOf(15.0, 5.0, 18.0)),
        listOf("tofu", "tempeh", "bean", "beans", "lentil") to Triple(260, "1 serving", doubleArrayOf(15.0, 25.0, 11.0)),
        listOf("cheese", "queso", "fromage", "formaggio", "kase", "käse", "mozzarella", "burrata", "ricotta", "feta", "halloumi", "brie", "fondue", "raclette") to Triple(300, "1 serving", doubleArrayOf(15.0, 10.0, 22.0)),
        listOf("chocolate", "candy", "fudge", "truffle", "praline", "nougat", "turron", "marzipan", "toffee", "caramel", "brigadeiro", "dulce") to Triple(230, "1 serving", doubleArrayOf(3.0, 26.0, 13.0)),
        listOf("juice", "smoothie", "shake", "lemonade") to Triple(160, "1 glass", doubleArrayOf(2.0, 36.0, 1.0)),
        listOf("coffee", "tea", "latte") to Triple(120, "1 cup", doubleArrayOf(4.0, 15.0, 4.0)),
        listOf("cocktail", "beer", "wine", "liqueur") to Triple(170, "1 glass", doubleArrayOf(0.5, 12.0, 0.0)),
        listOf("vegetable", "vegetables", "greens", "spinach", "cabbage", "mushroom", "eggplant", "aubergine", "zucchini", "potato", "patate", "papas", "batata", "kimchi", "sayur", "pickle", "ratatouille", "gratin", "beans", "chickpea", "ceci", "garbanzo", "okra", "cauliflower", "efo", "ugu") to
            Triple(150, "1 serving", doubleArrayOf(5.0, 15.0, 8.0)),
        listOf("fruit", "berry", "berries", "melon") to Triple(90, "1 cup", doubleArrayOf(1.0, 22.0, 0.4)),
    )

    private fun categoryGuess(q: String): NutritionInfo {
        val words = q.split(" ").toSet()
        for ((keys, v) in categories) {
            if (keys.any { k -> k in words || q.contains(k) }) {
                return NutritionInfo("", v.second, v.first, v.third[0], v.third[1], v.third[2])
            }
        }
        return NutritionInfo("", "1 serving", 350, 15.0, 40.0, 14.0)
    }

    private fun normalize(s: String) = s.lowercase()
        .replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun pretty(label: String) = label.trim().replace('_', ' ').replaceFirstChar { it.uppercase() }
}
