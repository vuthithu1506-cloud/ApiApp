package jp.techacademy.vuthi.thu.apiapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                ApiApp()
            }
        }
    }
}

@Composable
fun ApiApp() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val favoriteStore = remember {
        FavoriteStore(context)
    }

    var apiKey by remember {
        mutableStateOf("")
    }

    var keyword by remember {
        mutableStateOf("福岡")
    }

    var shops by remember {
        mutableStateOf<List<Shop>>(emptyList())
    }

    var favorites by remember {
        mutableStateOf(favoriteStore.getAll())
    }

    var selectedShop by remember {
        mutableStateOf<Shop?>(null)
    }

    var showFavorites by remember {
        mutableStateOf(false)
    }

    var loading by remember {
        mutableStateOf(false)
    }

    var searched by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    fun toggleFavorite(shop: Shop) {

        if (favoriteStore.isFavorite(shop.id)) {
            favoriteStore.remove(shop.id)
        } else {
            favoriteStore.add(shop)
        }

        favorites = favoriteStore.getAll()
    }

    BackHandler(enabled = selectedShop != null) {
        selectedShop = null
    }

    Scaffold { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),

            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {

            val currentShop = selectedShop

            if (currentShop != null) {

                ShopDetailScreen(
                    shop = currentShop,

                    isFavorite = favorites.any {
                        it.id == currentShop.id
                    },

                    onFavoriteClick = {
                        toggleFavorite(currentShop)
                    },

                    onBack = {
                        selectedShop = null
                    }
                )

            } else {

                Text(
                    text = "クーポン検索",
                    style = MaterialTheme
                        .typography.headlineMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showFavorites = false
                        }
                    ) {
                        Text("店舗一覧")
                    }

                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showFavorites = true
                        }
                    ) {
                        Text("お気に入り ${favorites.size}")
                    }
                }

                if (!showFavorites) {

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = {
                            apiKey = it
                        },
                        label = {
                            Text("APIキー")
                        },
                        visualTransformation =
                            PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = keyword,
                        onValueChange = {
                            keyword = it
                        },
                        label = {
                            Text("キーワード検索")
                        },
                        placeholder = {
                            Text("例：焼肉、ラーメン")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        modifier = Modifier.fillMaxWidth(),

                        enabled = !loading &&
                                apiKey.isNotBlank() &&
                                keyword.isNotBlank(),

                        onClick = {

                            loading = true
                            errorMessage = ""
                            searched = true

                            scope.launch {

                                try {

                                    shops = ShopApi.search(
                                        apiKey = apiKey.trim(),
                                        keyword = keyword.trim()
                                    )

                                } catch (e: CancellationException) {

                                    throw e

                                } catch (e: Exception) {

                                    shops = emptyList()
                                    errorMessage =
                                        "通信に失敗しました。" +
                                                "APIキーと通信環境を確認してください。"

                                } finally {

                                    loading = false
                                }
                            }
                        }
                    ) {
                        Text("検索")
                    }

                    if (loading) {
                        CircularProgressIndicator()
                    }

                    if (errorMessage.isNotEmpty()) {

                        Text(
                            text = errorMessage,
                            color = MaterialTheme
                                .colorScheme.error
                        )
                    }

                    if (
                        searched &&
                        !loading &&
                        shops.isEmpty() &&
                        errorMessage.isEmpty()
                    ) {
                        Text("該当する店舗はありません")
                    }

                } else {

                    Text(
                        text = "お気に入り一覧",
                        style = MaterialTheme
                            .typography.titleLarge
                    )

                    if (favorites.isEmpty()) {
                        Text("お気に入りはありません")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),

                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    items(
                        items = if (showFavorites) {
                            favorites
                        } else {
                            shops
                        },

                        key = { it.id }
                    ) { shop ->

                        ShopCard(
                            shop = shop,

                            isFavorite = favorites.any {
                                it.id == shop.id
                            },

                            onClick = {
                                selectedShop = shop
                            },

                            onFavoriteClick = {
                                toggleFavorite(shop)
                            }
                        )
                    }
                }

                TextButton(
                    onClick = {
                        uriHandler.openUri(
                            "https://webservice.recruit.co.jp/"
                        )
                    }
                ) {
                    Text(
                        "Powered by ホットペッパーグルメ Webサービス",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
fun ShopCard(
    shop: Shop,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            }
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = shop.name,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Text(text = shop.address)

            TextButton(
                onClick = onFavoriteClick
            ) {

                Text(
                    if (isFavorite) {
                        "♥ お気に入り削除"
                    } else {
                        "♡ お気に入り登録"
                    }
                )
            }
        }
    }
}

@Composable
fun ShopDetailScreen(
    shop: Shop,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onBack: () -> Unit
) {

    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),

        verticalArrangement =
            Arrangement.spacedBy(16.dp)
    ) {

        TextButton(
            onClick = onBack
        ) {
            Text("← 一覧に戻る")
        }

        Text(
            text = "クーポン詳細",
            style = MaterialTheme
                .typography.headlineMedium
        )

        Text(
            text = shop.name,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme
                .typography.titleLarge
        )

        Text("住所：${shop.address}")

        Text("アクセス：${shop.access}")

        Button(
            modifier = Modifier.fillMaxWidth(),

            enabled = shop.couponUrl.isNotBlank(),

            onClick = {
                uriHandler.openUri(shop.couponUrl)
            }
        ) {
            Text("クーポンを見る")
        }

        // 必須課題：お気に入り登録・削除

        if (isFavorite) {

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = onFavoriteClick
            ) {
                Text("♥ お気に入りから削除")
            }

        } else {

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onFavoriteClick
            ) {
                Text("♡ お気に入りに登録")
            }
        }
    }
}