package pos
import java.time.*

data class Product(val id: String, val category: String, val base: Long,
    val sizes: Map<String, Long> = emptyMap(), val groups: List<String> = emptyList())
data class Group(val id: String, val options: Map<String, Long>, val max: Int? = null,
    val maxDistinct: Int? = null, val maxPerOption: Int? = null)
data class Rule(val id: String, val option: String, val requires: List<String> = emptyList(),
    val excludes: List<String> = emptyList())
data class Promos(val freeCategory: String, val freeEvery: Int, val happyCategory: String,
    val happyPct: Int, val happyFrom: LocalTime, val happyTo: LocalTime,
    val t1Min: Long, val t1Off: Long, val coupon: String, val couponPct: Int,
    val couponCap: Long, val couponEnds: Instant, val vatPct: Int)
data class Catalog(val version: Int, val products: List<Product>, val groups: List<Group>,
    val rules: List<Rule>, val promos: Promos) {
    fun product(id: String) = products.first { it.id == id }
}
data class Selection(val productId: String, val size: String? = null, val options: Map<String, Int> = emptyMap())
data class Line(val selection: Selection, val qty: Int)
data class Violation(val id: String, val message: String)
data class Breakdown(val lineTotals: List<Long>, val p1: Long, val p2: Long, val subtotal: Long,
    val discountId: String?, val discount: Long, val vat: Long, val payable: Long, val couponError: String?)

fun validate(selection: Selection, product: Product, catalog: Catalog): List<Violation> {
    val out = mutableListOf<Violation>()
    if (product.sizes.isNotEmpty() && selection.size !in product.sizes) out += Violation("size", "A size is required")
    if (product.sizes.isEmpty() && selection.size != null) out += Violation("size", "This product has no sizes")
    val picked = selection.options.filterValues { it != 0 }
    val groups = catalog.groups.filter { it.id in product.groups }
    picked.forEach { (o, q) ->
        if (q < 0 || groups.none { o in it.options }) out += Violation(o, "$o is not allowed")
    }
    for (g in groups) {
        val mine = picked.filterKeys { it in g.options }
        if (g.max != null && mine.values.sum() > g.max) out += Violation(g.id, "${g.id}: max ${g.max}")
        if (g.maxDistinct != null && mine.size > g.maxDistinct)
            out += Violation(g.id, "${g.id}: at most ${g.maxDistinct} different")
        if (g.maxPerOption != null) mine.filterValues { it > g.maxPerOption }.keys
            .forEach { out += Violation(g.id, "$it: max ${g.maxPerOption}") }
    }
    for (r in catalog.rules.filter { it.option in picked }) {
        if (r.requires.isNotEmpty() && r.requires.none { it in picked })
            out += Violation(r.id, "${r.option} requires ${r.requires.joinToString(" or ")}")
        r.excludes.filter { it in picked }.forEach { out += Violation(r.id, "${r.option} excludes $it") }
    }
    return out
}

fun unitPrice(s: Selection, c: Catalog): Long {
    val p = c.product(s.productId)
    val prices = c.groups.filter { it.id in p.groups }.flatMap { it.options.entries }.associate { it.toPair() }
    return p.base + (s.size?.let { p.sizes.getValue(it) } ?: 0L) +
        s.options.entries.sumOf { prices.getValue(it.key) * it.value }
}

private fun pct(amount: Long, p: Int) = (amount * p + 50) / 100

fun priceOrder(lines: List<Line>, catalog: Catalog, coupon: String?, serverTime: Instant): Breakdown {
    val pr = catalog.promos
    val units = lines.map { unitPrice(it.selection, catalog) }
    val totals = lines.indices.map { units[it] * lines[it].qty }
    fun category(i: Int) = catalog.product(lines[i].selection.productId).category
    val free = lines.indices.filter { category(it) == pr.freeCategory }
        .flatMap { i -> List(lines[i].qty) { units[i] } }.sorted()
    val p1 = free.take(free.size / pr.freeEvery).sum()
    val time = serverTime.atZone(ZoneId.of("Asia/Dhaka")).toLocalTime()
    val happy = time >= pr.happyFrom && time < pr.happyTo
    val p2 = if (happy) lines.indices.filter { category(it) == pr.happyCategory }
        .sumOf { pct(totals[it], pr.happyPct) } else 0L
    val subtotal = totals.sum() - p1 - p2
    val t1 = if (subtotal >= pr.t1Min) pr.t1Off else 0L
    var error: String? = null
    var c1 = 0L
    if (coupon != null) {
        if (coupon != pr.coupon) error = "Unknown coupon"
        else if (!serverTime.isBefore(pr.couponEnds)) error = "Coupon expired"
        else c1 = minOf(pct(subtotal, pr.couponPct), pr.couponCap)
    }
    val discount = maxOf(t1, c1)
    val id = when { discount == 0L -> null; c1 > t1 -> pr.coupon; else -> "T1" }
    val net = subtotal - discount
    val vat = pct(net, pr.vatPct)
    return Breakdown(totals, p1, p2, subtotal, id, discount, vat, (net + vat + 50) / 100 * 100, error)
}
