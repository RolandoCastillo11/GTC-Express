package com.example.app_tienda_conveniencia

import android.widget.ImageView
import coil.load

object ProductImageHelper {

    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 6a) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    fun categoryDrawableFor(categoryId: Int?): Int {
        return when (categoryId) {
            1 -> R.drawable.img_cat_bebidas
            2 -> R.drawable.img_cat_botanas
            3 -> R.drawable.img_cat_lacteos
            4 -> R.drawable.img_cat_abarrotes
            5 -> R.drawable.img_cat_higiene
            else -> R.drawable.ic_placeholder
        }
    }

    fun resolveImageUrl(product: Product): String? {
        val raw = product.imagen_url?.trim()
        if (!raw.isNullOrBlank()) return raw

        val name = product.nombre.lowercase()
        return when {
            name.contains("coca") && name.contains("sin") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81244771/7501055320639_00.jpg"
            name.contains("coca") || name.contains("refresco") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81244368/75007614_00.jpg"
            name.contains("pepsi") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81625713/7501031310012_00.jpg"
            name.contains("agua") || name.contains("ciel") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81244299/7501055310883_00.jpg"
            name.contains("gatorade") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81631870/36731106018_00.jpg"
            name.contains("monster") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81246997/815154022705_00.jpg"
            name.contains("red bull") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/80696866/9002490100070_00.jpg"
            name.contains("del valle") || name.contains("jugo") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81559448/32239052000_00.jpg"
            name.contains("sabritas") || name.contains("papa") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81262973/7501011167650_00.jpg"
            name.contains("doritos") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81178263/7500478034284_00.jpg"
            name.contains("takis") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/78259588/7500810022405_00.jpg"
            name.contains("ruffles") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81250615/7500478007981_00.jpg"
            name.contains("gansito") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81568490/7501000153107_00.jpg"
            name.contains("emperador") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81660710/7500478043767_00.jpg"
            name.contains("chokis") || name.contains("galleta") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81628660/7500478008957_00.jpg"
            name.contains("hot nuts") || name.contains("cacahuate") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/80468772/757528027476_00.jpg"
            name.contains("leche") && name.contains("deslactosada") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81102827/7501020515398_00.jpg"
            name.contains("leche") || name.contains("lala") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81630625/7501020526066_00.jpg"
            name.contains("yakult") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81260029/7501025511005_00.jpg"
            name.contains("yogurt") || name.contains("danone") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/79163531/7506443109858_00.jpg"
            name.contains("philadelphia") || name.contains("queso") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81643542/7622210265999_00.jpg"
            name.contains("maruchan") || name.contains("sopa") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81271137/41789002960_00.jpg"
            name.contains("pan") || name.contains("bimbo") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81301241/7500810029183_00.jpg"
            name.contains("nescafe") || name.contains("nescafé") || name.contains("cafe") || name.contains("café") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81557156/7501059224827_00.jpg"
            name.contains("atun") || name.contains("atún") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81632157/7501045401386_00.jpg"
            name.contains("frijoles") || name.contains("isadora") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/80697290/7501071307751_00.jpg"
            name.contains("mayonesa") || name.contains("mccormick") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81644882/7501003301819_00.jpg"
            name.contains("jalape") || name.contains("costeña") || name.contains("costena") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81627190/7501017005765_00.jpg"
            name.contains("valentina") || name.contains("salsa") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81246455/97339000054_00.jpg"
            name.contains("tajin") || name.contains("tajín") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/81570791/633148100013_00.jpg"
            name.contains("colgate") || name.contains("pasta") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/82122492/7509546684505_00.jpg"
            name.contains("palmolive") || name.contains("jabon") || name.contains("jabón") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/82199312/7509546682518_00.jpg"
            name.contains("regio") || name.contains("papel") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/82143265/7501036628402_00.jpg"
            name.contains("shampoo") || name.contains("head") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/82111073/7500435161602_00.jpg"
            name.contains("rexona") || name.contains("desodorante") ->
                "https://chedrauimx.vteximg.com.br/arquivos/ids/82139679/7891150100503_00.jpg"
            else -> null
        }
    }

    fun loadProductImage(imageView: ImageView, product: Product) {
        val fallbackRes = categoryDrawableFor(product.id_categoria)
        val url = resolveImageUrl(product)
        if (url != null) {
            imageView.load(url) {
                addHeader("User-Agent", BROWSER_UA)
                crossfade(true)
                placeholder(fallbackRes)
                error(fallbackRes)
            }
        } else {
            imageView.setImageResource(fallbackRes)
        }
    }
}
