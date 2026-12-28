package jp.techacademy.vuthi.thu.apiapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class FavoriteStore(context: Context) {

    private val preferences =
        context.getSharedPreferences(
            "favorites",
            Context.MODE_PRIVATE
        )

    fun getAll(): List<Shop> {

        val json = preferences.getString(
            "shop_list",
            "[]"
        ) ?: "[]"

        val array = JSONArray(json)
        val shops = mutableListOf<Shop>()

        for (i in 0 until array.length()) {

            val item = array.getJSONObject(i)

            shops.add(
                Shop(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    address = item.optString("address"),
                    access = item.optString("access"),
                    couponUrl = item.optString("couponUrl")
                )
            )
        }

        return shops
    }

    fun isFavorite(id: String): Boolean {
        return getAll().any { it.id == id }
    }

    fun add(shop: Shop) {

        val shops = getAll().toMutableList()

        if (shops.none { it.id == shop.id }) {

            shops.add(shop)
            save(shops)
        }
    }

    fun remove(id: String) {

        val shops = getAll().filter {
            it.id != id
        }

        save(shops)
    }

    private fun save(shops: List<Shop>) {

        val array = JSONArray()

        shops.forEach { shop ->

            val item = JSONObject()

            item.put("id", shop.id)
            item.put("name", shop.name)
            item.put("address", shop.address)
            item.put("access", shop.access)
            item.put("couponUrl", shop.couponUrl)

            array.put(item)
        }

        preferences.edit()
            .putString("shop_list", array.toString())
            .apply()
    }
}