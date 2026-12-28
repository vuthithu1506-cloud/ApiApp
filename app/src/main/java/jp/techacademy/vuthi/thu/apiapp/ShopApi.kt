package jp.techacademy.vuthi.thu.apiapp

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ShopApi {

    suspend fun search(
        apiKey: String,
        keyword: String
    ): List<Shop> = withContext(Dispatchers.IO) {

        val url = Uri.parse(
            "https://webservice.recruit.co.jp/hotpepper/gourmet/v1/"
        ).buildUpon()
            .appendQueryParameter("key", apiKey)
            .appendQueryParameter("keyword", keyword)
            .appendQueryParameter("format", "json")
            .appendQueryParameter("count", "50")
            .appendQueryParameter("ktai_coupon", "0")
            .build()
            .toString()

        val connection =
            URL(url).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            if (connection.responseCode != 200) {
                throw Exception("API通信エラー")
            }

            val response = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val results = JSONObject(response)
                .getJSONObject("results")

            if (results.has("error")) {
                throw Exception("APIリクエストエラー")
            }

            val shops =
                results.optJSONArray("shop") ?: JSONArray()

            val shopList = mutableListOf<Shop>()

            for (i in 0 until shops.length()) {

                val item = shops.getJSONObject(i)
                val coupon = item.optJSONObject("coupon_urls")

                val couponUrl = coupon
                    ?.optString("sp", "")
                    .orEmpty()
                    .ifBlank {
                        coupon?.optString("pc", "").orEmpty()
                    }

                shopList.add(
                    Shop(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        address = item.optString("address"),
                        access = item.optString("access"),
                        couponUrl = couponUrl
                    )
                )
            }

            shopList

        } finally {
            connection.disconnect()
        }
    }
}