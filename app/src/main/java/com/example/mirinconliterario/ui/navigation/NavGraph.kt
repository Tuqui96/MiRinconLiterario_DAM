/**
 * Mi Rincón Literario
 * Fichero: NavGraph.kt
 * Funcionalidad: Rutas de la app, barra de navegación inferior y grafo de Navigation Compose.
 *                Si hay sesión iniciada, tras el Splash se va directamente a Inicio.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.model.TipoNotificacion
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.screens.auth.ForgotPasswordScreen
import com.example.mirinconliterario.ui.screens.auth.LoginScreen
import com.example.mirinconliterario.ui.screens.auth.RegisterScreen
import com.example.mirinconliterario.ui.screens.auth.SplashScreen
import com.example.mirinconliterario.ui.screens.authors.AuthorScreen
import com.example.mirinconliterario.ui.screens.book.BookDetailScreen
import com.example.mirinconliterario.ui.screens.buddyread.BuddyReadDetailScreen
import com.example.mirinconliterario.ui.screens.buddyread.BuddyReadsScreen
import com.example.mirinconliterario.ui.screens.buddyread.NewBuddyReadScreen
import com.example.mirinconliterario.ui.screens.collections.CollectionDetailScreen
import com.example.mirinconliterario.ui.screens.collections.CollectionsScreen
import com.example.mirinconliterario.ui.screens.community.CommunityScreen
import com.example.mirinconliterario.ui.screens.groups.GroupDetailScreen
import com.example.mirinconliterario.ui.screens.groups.GroupsScreen
import com.example.mirinconliterario.ui.screens.home.HomeScreen
import com.example.mirinconliterario.ui.screens.importbooks.ImportScreen
import com.example.mirinconliterario.ui.screens.library.LibraryScreen
import com.example.mirinconliterario.ui.screens.notifications.NotificationsScreen
import com.example.mirinconliterario.ui.screens.profile.ProfileScreen
import com.example.mirinconliterario.ui.screens.quotes.QuotesScreen
import com.example.mirinconliterario.ui.screens.search.SearchScreen
import com.example.mirinconliterario.ui.screens.stats.StatsScreen
import com.example.mirinconliterario.util.NotificationHelper

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT = "forgot"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val COMMUNITY = "community"
    const val PROFILE = "profile"
    const val BOOK = "book/{bookId}"
    const val QUOTES = "quotes/{bookId}"
    const val COLLECTIONS = "collections"
    const val COLLECTION = "collection/{id}"
    const val AUTHOR = "author/{authorId}"
    const val STATS = "stats"
    const val IMPORT = "import"
    const val USER = "user/{uid}"
    const val BUDDY_LIST = "buddyreads"
    const val BUDDY = "buddyread/{id}"
    const val NEW_BUDDY = "newbuddy/{bookId}/{groupId}"
    const val GROUPS = "groups"
    const val GROUP = "group/{id}"
    const val NOTIFICATIONS = "notifications"

    fun book(id: String) = "book/$id"
    fun quotes(bookId: String) = "quotes/$bookId"
    fun collection(id: String) = "collection/$id"
    fun author(id: String) = "author/$id"
    fun user(uid: String) = "user/$uid"
    fun buddy(id: String) = "buddyread/$id"
    /** bookId y groupId usan "none" cuando no aplican. */
    fun newBuddy(bookId: String = "none", groupId: String = "none") = "newbuddy/$bookId/$groupId"
    fun group(id: String) = "group/$id"
}

private data class BottomItem(val route: String, val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val bottomItems = listOf(
    BottomItem(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    BottomItem(Routes.LIBRARY, R.string.nav_library, Icons.Filled.LibraryBooks),
    BottomItem(Routes.SEARCH, R.string.nav_search, Icons.Filled.Search),
    BottomItem(Routes.COMMUNITY, R.string.nav_community, Icons.Filled.Group),
    BottomItem(Routes.PROFILE, R.string.nav_profile, Icons.Filled.Person)
)

@Composable
fun AppNavGraph(mainVm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val backEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backEntry?.destination?.route
    val unread by mainVm.unread.collectAsStateWithLifecycle()

    // Permiso de notificaciones (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    // Notificaciones del sistema mientras la app está abierta
    LaunchedEffect(Unit) { mainVm.incoming.collect { NotificationHelper.show(context, it) } }

    // La barra inferior se ve en todas las pantallas salvo en el arranque y en el acceso (login, registro, contraseña)
    val showBottomBar = currentRoute != null && currentRoute !in setOf(Routes.SPLASH, Routes.LOGIN, Routes.REGISTER, Routes.FORGOT)

    // Los insets del sistema los gestiona cada pantalla (TopAppBar) y la barra inferior;
    // en pantallas sin barra inferior se añade el padding de la barra de navegación.
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) NavigationBar {
                bottomItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            // Si la sección ya está en la pila (p. ej. estoy en la ficha de un libro abierto desde la
                            // biblioteca) se vuelve a ella; si no, se navega a ella como pestaña principal.
                            if (!nav.popBackStack(item.route, inclusive = false)) {
                                nav.navigate(item.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            }
                        },
                        icon = { Icon(item.icon, null) },
                        label = { Text(stringResource(item.labelRes)) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            nav, startDestination = Routes.SPLASH,
            modifier = Modifier.padding(padding).then(if (showBottomBar) Modifier else Modifier.navigationBarsPadding())
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(hasSession = Graph.authRepository.isLoggedIn) { logged ->
                    if (logged) mainVm.start(Session.uid)
                    nav.navigate(if (logged) Routes.HOME else Routes.LOGIN) { popUpTo(Routes.SPLASH) { inclusive = true } }
                }
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onLoggedIn = { mainVm.start(Session.uid); nav.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } } },
                    onRegister = { nav.navigate(Routes.REGISTER) },
                    onForgot = { nav.navigate(Routes.FORGOT) }
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(
                    onRegistered = { mainVm.start(Session.uid); nav.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } } },
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Routes.FORGOT) { ForgotPasswordScreen(onBack = { nav.popBackStack() }) }

            composable(Routes.HOME) {
                HomeScreen(unread = unread, onOpenBook = { nav.navigate(Routes.book(it)) },
                    onOpenNotifications = { nav.navigate(Routes.NOTIFICATIONS) },
                    onOpenSearch = { nav.navigate(Routes.SEARCH) })
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(onOpenBook = { nav.navigate(Routes.book(it)) }, onOpenCollections = { nav.navigate(Routes.COLLECTIONS) })
            }
            composable(Routes.SEARCH) { SearchScreen(onOpenBook = { nav.navigate(Routes.book(it)) }) }
            composable(Routes.COMMUNITY) {
                CommunityScreen(onOpenUser = { nav.navigate(Routes.user(it)) }, onOpenBook = { nav.navigate(Routes.book(it)) },
                    onOpenBuddyReads = { nav.navigate(Routes.BUDDY_LIST) }, onOpenGroups = { nav.navigate(Routes.GROUPS) })
            }
            composable(Routes.PROFILE) {
                ProfileScreen(uid = null, onOpenBook = { nav.navigate(Routes.book(it)) },
                    onOpenStats = { nav.navigate(Routes.STATS) }, onOpenQuotes = { nav.navigate(Routes.quotes("all")) },
                    onOpenCollections = { nav.navigate(Routes.COLLECTIONS) }, onBack = null,
                    onOpenImport = { nav.navigate(Routes.IMPORT) },
                    onLogout = {
                        mainVm.stop(); Session.clear(); Graph.authRepository.logout()
                        nav.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
                    })
            }
            composable(Routes.USER, listOf(navArgument("uid") { type = NavType.StringType })) { e ->
                ProfileScreen(uid = e.arguments?.getString("uid"), onOpenBook = { nav.navigate(Routes.book(it)) },
                    onOpenStats = {}, onOpenQuotes = {}, onOpenCollections = {}, onBack = { nav.popBackStack() }, onLogout = {})
            }
            composable(Routes.BOOK, listOf(navArgument("bookId") { type = NavType.StringType })) { e ->
                BookDetailScreen(
                    bookId = e.arguments?.getString("bookId").orEmpty(), onBack = { nav.popBackStack() },
                    onOpenAuthor = { nav.navigate(Routes.author(it)) },
                    onOpenQuotes = { nav.navigate(Routes.quotes(it)) },
                    onNewBuddyRead = { nav.navigate(Routes.newBuddy(bookId = it)) }
                )
            }
            composable(Routes.QUOTES, listOf(navArgument("bookId") { type = NavType.StringType })) { e ->
                QuotesScreen(bookId = e.arguments?.getString("bookId").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable(Routes.COLLECTIONS) {
                CollectionsScreen(onBack = { nav.popBackStack() }, onOpenCollection = { nav.navigate(Routes.collection(it)) })
            }
            composable(Routes.COLLECTION, listOf(navArgument("id") { type = NavType.StringType })) { e ->
                CollectionDetailScreen(id = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() },
                    onOpenBook = { nav.navigate(Routes.book(it)) })
            }
            composable(Routes.AUTHOR, listOf(navArgument("authorId") { type = NavType.StringType })) { e ->
                AuthorScreen(authorId = e.arguments?.getString("authorId").orEmpty(), onBack = { nav.popBackStack() },
                    onOpenBook = { nav.navigate(Routes.book(it)) })
            }
            composable(Routes.STATS) { StatsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.IMPORT) { ImportScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.BUDDY_LIST) {
                BuddyReadsScreen(onBack = { nav.popBackStack() }, onOpenBuddy = { nav.navigate(Routes.buddy(it)) },
                    onNew = { nav.navigate(Routes.newBuddy()) })
            }
            composable(Routes.NEW_BUDDY, listOf(navArgument("bookId") { type = NavType.StringType },
                navArgument("groupId") { type = NavType.StringType })) { e ->
                NewBuddyReadScreen(
                    bookId = e.arguments?.getString("bookId").orEmpty().takeIf { it != "none" },
                    groupId = e.arguments?.getString("groupId").orEmpty().takeIf { it != "none" },
                    onBack = { nav.popBackStack() },
                    onCreated = { id -> nav.navigate(Routes.buddy(id)) { popUpTo(Routes.NEW_BUDDY) { inclusive = true } } }
                )
            }
            composable(Routes.BUDDY, listOf(navArgument("id") { type = NavType.StringType })) { e ->
                BuddyReadDetailScreen(id = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable(Routes.GROUPS) {
                GroupsScreen(onBack = { nav.popBackStack() }, onOpenGroup = { nav.navigate(Routes.group(it)) })
            }
            composable(Routes.GROUP, listOf(navArgument("id") { type = NavType.StringType })) { e ->
                val gid = e.arguments?.getString("id").orEmpty()
                GroupDetailScreen(id = gid, onBack = { nav.popBackStack() },
                    onOpenBuddy = { nav.navigate(Routes.buddy(it)) },
                    onNewBuddy = { nav.navigate(Routes.newBuddy(groupId = gid)) },
                    onOpenBook = { nav.navigate(Routes.book(it)) })
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(onBack = { nav.popBackStack() }, onOpen = { n -> navigateFromNotification(nav, n) })
            }
        }
    }
}

/** Lleva a la pantalla relacionada con la notificación. */
private fun navigateFromNotification(nav: NavHostController, n: AppNotification) {
    when (n.type) {
        TipoNotificacion.INVITACION_LECTURA -> nav.navigate(Routes.buddy(n.refId))
        TipoNotificacion.INVITACION_GRUPO, TipoNotificacion.ACTIVIDAD_GRUPO -> nav.navigate(Routes.group(n.refId))
        TipoNotificacion.ME_GUSTA, TipoNotificacion.RESPUESTA -> nav.navigate(Routes.book(n.refId))
        TipoNotificacion.NUEVO_SEGUIDOR -> nav.navigate(Routes.user(n.refId))
    }
}
