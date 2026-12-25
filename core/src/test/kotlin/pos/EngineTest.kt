package pos
import java.time.*
import org.junit.Assert.assertEquals
import org.junit.Test

class EngineTest {
    private fun at(s: String) = LocalDateTime.parse(s).atZone(ZoneId.of("Asia/Dhaka")).toInstant()
    private val drink = listOf("milk", "shots", "syrup")
    private val cat = Catalog(1, listOf(
        Product("americano", "BEVERAGE", 18000, mapOf("R" to 0L, "L" to 4000L), drink),
        Product("latte", "BEVERAGE", 22000, mapOf("R" to 0L, "L" to 5000L), drink),
        Product("tea", "BEVERAGE", 12000, mapOf("R" to 0L, "L" to 3000L), listOf("syrup")),
        Product("sandwich", "FOOD", 32000), Product("wrap", "FOOD", 26000),
        Product("croissant", "BAKERY", 15000), Product("brownie", "BAKERY", 12000)),
        listOf(Group("milk", mapOf("oat" to 6000L, "almond" to 7000L), max = 1),
            Group("shots", mapOf("shot" to 5000L), max = 2),
            Group("syrup", mapOf("vanilla" to 3000L, "caramel" to 3000L, "hazelnut" to 3500L),
                maxDistinct = 2, maxPerOption = 1)),
        listOf(Rule("R1", "hazelnut", requires = listOf("oat", "almond")),
            Rule("R2", "almond", excludes = listOf("caramel"))),
        Promos("BAKERY", 3, "BEVERAGE", 10, LocalTime.of(15, 0), LocalTime.of(17, 0),
            100000, 8000, "DEVS10", 10, 12000, at("2026-12-01T00:00"), 5))

    private fun line(id: String, qty: Int = 1, size: String? = null, vararg o: Pair<String, Int>) =
        Line(Selection(id, size, mapOf(*o)), qty)
    private val x = line("latte", 2, "L", "oat" to 1, "shot" to 1, "vanilla" to 1)
    private val tc06 = listOf(x, line("croissant", 2), line("brownie", 2))
    private fun pay(time: String, lines: List<Line> = tc06, coupon: String? = "DEVS10") =
        priceOrder(lines, cat, coupon, at(time))
    private fun errors(l: Line) = validate(l.selection, cat.product(l.selection.productId), cat).map { it.id }

    @Test fun validation() {
        assertEquals(listOf("size"), errors(line("latte")))
        assertEquals(listOf("shots"), errors(line("americano", 1, "R", "shot" to 3)))
        assertEquals(listOf("R1"), errors(line("latte", 1, "R", "hazelnut" to 1)))
        assertEquals(listOf("syrup", "R2"), errors(line("latte", 1, "L",
            "almond" to 1, "caramel" to 1, "hazelnut" to 1, "vanilla" to 1)))
    }

    @Test fun unitPrices() {
        assertEquals(41000L, unitPrice(x.selection, cat))
        assertEquals(31000L, unitPrice(line("americano", 1, "R", "shot" to 2, "caramel" to 1).selection, cat))
        assertEquals(18000L, unitPrice(line("tea", 1, "L", "vanilla" to 1).selection, cat))
    }

    @Test fun orders() {
        val a = pay("2026-11-20T15:30")
        assertEquals(listOf(12000L, 8200L, 115800L, 11580L, 5211L, 109400L),
            listOf(a.p1, a.p2, a.subtotal, a.discount, a.vat, a.payable))
        assertEquals(117600L, pay("2026-11-20T17:00").payable)
        assertEquals(113200L, pay("2026-12-01T15:30").payable)
        assertEquals(121600L, pay("2026-11-20T15:30", tc06 + line("brownie")).payable) // Q6
    }

    @Test fun seedDay() {
        fun p(t: String, c: String?, vararg l: Line) = pay("2026-11-20T$t", l.toList(), c).payable
        val got = listOf(
            p("08:40", null, line("americano", 1, "R"), line("croissant")),
            p("15:10", null, line("latte", 2, "L", "oat" to 1), line("brownie", 3)),
            p("16:59", "DEVS10", line("tea", 3, "L"), line("sandwich", 2)),
            p("17:00", null, line("americano", 1, "L", "oat" to 1, "shot" to 2, "hazelnut" to 1),
                line("wrap", 2), line("brownie"), line("croissant", 2)),
            p("11:20", "DEVS10", line("latte", 1, "R", "almond" to 1), line("wrap")),
            p("15:45", null, line("croissant", 6), line("americano", 2, "R")))
        println("O1-O6 poisha: $got total=${got.sum()}")
        assertEquals(listOf(34700L, 87600L, 98800L, 121300L, 52000L, 97000L), got)
    }
}
