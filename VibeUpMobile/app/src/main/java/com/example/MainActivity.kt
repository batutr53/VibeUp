package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.presentation.navigation.Screen
import com.example.presentation.screens.auth.LoginScreen
import com.example.presentation.screens.auth.RegisterScreen
import com.example.presentation.screens.auth.SplashScreen
import com.example.presentation.screens.create_event.CreateEventScreen
import com.example.presentation.screens.motor_ride.CreateMotorRideScreen
import com.example.presentation.screens.motor_ride.MotorRideLiveScreen
import com.example.presentation.screens.foot_activity.CreateFootActivityScreen
import com.example.presentation.screens.foot_activity.FootActivityLiveScreen
import com.example.presentation.screens.discover.DiscoverScreen
import com.example.presentation.screens.discover.AdvancedSearchScreen
import com.example.presentation.screens.event_detail.EventDetailScreen
import com.example.presentation.screens.home.HomeScreen
import com.example.presentation.screens.owner.VenueOwnerDashboardScreen
import com.example.presentation.screens.admin.AdminVenueReviewScreen
import com.example.presentation.screens.premium.PremiumPlansScreen
import com.example.presentation.screens.profile.GamificationScreen
import com.example.presentation.screens.profile.ProfileEditScreen
import com.example.presentation.screens.profile.ProfileScreen
import com.example.presentation.screens.profile.ProfileSettingsScreen
import com.example.presentation.screens.profile.FavoritesScreen
import com.example.presentation.screens.profile.TrustCenterScreen
import com.example.presentation.screens.profile.ClubCalendarScreen
import com.example.presentation.screens.social.CreatePostScreen
import com.example.presentation.screens.social.CreateStoryScreen
import com.example.presentation.screens.social.ClubsScreen
import com.example.presentation.screens.social.ClubProfileScreen
import com.example.presentation.screens.social.BlockedUsersScreen
import com.example.presentation.screens.social.FollowRequestsScreen
import com.example.presentation.screens.social.SocialConnectionsScreen
import com.example.presentation.screens.social.PostDetailScreen
import com.example.presentation.screens.social.PrivacySettingsScreen
import com.example.presentation.screens.social.NotificationsScreen
import com.example.presentation.screens.social.ReportScreen
import com.example.presentation.screens.social.ShareToChatScreen
import com.example.presentation.screens.social.SocialFeedScreen
import com.example.presentation.screens.social.StoryViewerScreen
import com.example.presentation.screens.social.UserProfileByUsernameScreen
import com.example.presentation.screens.social.UserProfileScreen
import com.example.presentation.screens.reservation.ReservationScreen
import com.example.presentation.screens.reservation.ReservationDetailScreen
import com.example.presentation.screens.teams.TeamDetailScreen
import com.example.presentation.screens.teams.TeamsScreen
import com.example.presentation.screens.venues.VenueDetailScreen
import com.example.presentation.screens.venues.VenuesScreen
import com.example.presentation.screens.chat.ChatsScreen
import com.example.presentation.screens.chat.ChatDetailScreen
import com.example.presentation.screens.chat.ChatRoomInfoScreen
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.isCompactWidth
import com.example.notifications.NotificationNavigationManager

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationNavigationManager.handleIntent(intent)

        // Extract container and viewmodel cleanly
        val appContainer = (application as VibeUpApp).container
        val viewModel: AppViewModel by viewModels {
            AppViewModel.provideFactory(appContainer)
        }

        setContent {
            MyApplicationTheme {
                MainAppContainer(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NotificationNavigationManager.handleIntent(intent)
    }
}

@Composable
fun MainAppContainer(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Splash.route
    val currentRouteKey = currentRoute.substringBefore("?")
    val currentUser by viewModel.currentUser.collectAsState()
    val pendingNotificationTarget by NotificationNavigationManager.pendingTarget.collectAsState()
    val context = LocalContext.current
    val routeRefreshTimes = remember { mutableStateMapOf<String, Long>() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            viewModel.ensureDeviceRegistered()
        }
    }

    LaunchedEffect(currentUser?.id, currentRoute, pendingNotificationTarget?.route) {
        val target = pendingNotificationTarget ?: return@LaunchedEffect
        if (currentUser == null) return@LaunchedEffect
        if (currentRoute == Screen.Splash.route ||
            currentRoute == Screen.Login.route ||
            currentRoute == Screen.Register.route
        ) {
            return@LaunchedEffect
        }
        if (currentRoute == target.route) {
            NotificationNavigationManager.clear()
            return@LaunchedEffect
        }

        navController.navigate(target.route) {
            launchSingleTop = true
        }
        NotificationNavigationManager.clear()
    }

    LaunchedEffect(currentUser?.id, currentRoute) {
        if (currentUser == null) return@LaunchedEffect
        val routeKey = currentRoute.substringBefore("?")
        val shouldRefresh = routeKey in setOf(
            Screen.Home.route,
            Screen.Discover.route,
            Screen.SocialFeed.route,
            Screen.Chats.route,
            Screen.Teams.route,
            Screen.Venues.route,
            Screen.Profile.route
        )
        if (!shouldRefresh) return@LaunchedEffect

        val now = System.currentTimeMillis()
        val lastRefreshAt = routeRefreshTimes[routeKey] ?: 0L
        if (now - lastRefreshAt >= 30_000L) {
            routeRefreshTimes[routeKey] = now
            viewModel.refreshForRoute(routeKey)
        }
    }

    // Define items for the bottom navigation bar
    val navigationItems = listOf(
        BottomNavItem("Ana", Screen.Home.route, Icons.Default.Home, Icons.Outlined.Home),
        BottomNavItem("Keşfet", Screen.Discover.route, Icons.Default.Explore, Icons.Outlined.Explore),
        BottomNavItem("Akış", Screen.SocialFeed.route, Icons.Default.DynamicFeed, Icons.Outlined.DynamicFeed),
        BottomNavItem("Sohbet", Screen.Chats.route, Icons.Default.Chat, Icons.Outlined.Chat),
        BottomNavItem("Saha", Screen.Venues.route, Icons.Default.Map, Icons.Outlined.Map),
        BottomNavItem("Profil", Screen.Profile.route, Icons.Default.Person, Icons.Outlined.Person)
    )

    // Only show bottom navigation on core layout screens
    val showBottomBar = remember(currentRouteKey) {
                currentRouteKey == Screen.Home.route ||
                currentRouteKey == Screen.Discover.route ||
                currentRouteKey == Screen.SocialFeed.route ||
                currentRouteKey == Screen.Teams.route ||
                currentRouteKey == Screen.Venues.route ||
                currentRouteKey == Screen.Profile.route ||
                currentRouteKey == Screen.Chats.route
    }

    val compactNav = isCompactWidth()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            if (showBottomBar && currentRoute != Screen.CreateEvent.route) {
                val fabActionConfig = contextualFabAction(currentRoute)
                if (fabActionConfig != null) {
                    val fabLabel = fabActionConfig.label
                    val fabAction = {
                        if (fabActionConfig.route == Screen.Teams.route) {
                            navController.navigate("${Screen.Teams.route}?create=true") {
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(fabActionConfig.route)
                        }
                    }
                    ExtendedFloatingActionButton(
                        onClick = fabAction,
                        icon = {
                            Icon(
                                fabActionConfig.icon,
                                contentDescription = fabLabel
                            )
                        },
                        text = { Text(fabLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = MaterialTheme.shapes.large,
                        expanded = !compactNav || fabActionConfig.alwaysShowLabel
                    )
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    val currentDest = navBackStackEntry?.destination
                    navigationItems.forEach { item ->
                        val destinationRoute = currentDest?.route.orEmpty()
                        val isSel = destinationRoute == item.route ||
                                destinationRoute.startsWith(item.route + "?") ||
                                destinationRoute.startsWith(item.route + "/")
                        NavigationBarItem(
                            selected = isSel,
                            onClick = {
                                if (isSel) {
                                    viewModel.refreshForRoute(item.route)
                                } else if (item.route == Screen.Home.route) {
                                    viewModel.refreshForRoute(Screen.Home.route)
                                    val returnedToHome = navController.popBackStack(Screen.Home.route, inclusive = false)
                                    if (!returnedToHome) {
                                        navController.navigate(Screen.Home.route) {
                                            launchSingleTop = true
                                        }
                                    }
                                } else {
                                    navController.navigate(item.route) {
                                        popUpTo(Screen.Home.route) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSel) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.title
                                )
                            },
                            alwaysShowLabel = isSel,
                            label = {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            AppNavigationHost(
                navController = navController,
                viewModel = viewModel
            )
        }
    }
}

@Composable
fun AppNavigationHost(
    navController: NavHostController,
    viewModel: AppViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // 1. Splash Screen
        composable(Screen.Splash.route) {
            SplashScreen(
                viewModel = viewModel,
                onNavigate = { isLoggedIn ->
                    if (isLoggedIn) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        // 2. Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        // Register Screen
        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = viewModel,
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                }
            )
        }

        // 3. Home Screen
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = viewModel,
                onCategoryClick = { selectedCategory ->
                    navController.navigate(Screen.Discover.route + "?category=$selectedCategory")
                },
                onEventClick = { eventId ->
                    navController.navigate(Screen.EventDetail.createRoute(eventId))
                },
                onTeamClick = { teamId ->
                    navController.navigate(Screen.TeamDetail.createRoute(teamId))
                },
                onVenueClick = { venueId ->
                    navController.navigate(Screen.VenueDetail.createRoute(venueId))
                },
                onSearchClick = {
                    navController.navigate(Screen.AdvancedSearch.route)
                },
                onTeamsClick = {
                    navController.navigate(Screen.Teams.route)
                },
                onVenuesClick = {
                    navController.navigate(Screen.Venues.route)
                },
                onCreateEventClick = {
                    navController.navigate(Screen.CreateEvent.route)
                },
                onUserClick = { userId ->
                    navController.navigate(Screen.UserProfile.createRoute(userId))
                },
                onPostClick = { postId ->
                    navController.navigate(Screen.PostDetail.createRoute(postId))
                },
                onStoryClick = { storyId ->
                    navController.navigate(Screen.StoryViewer.createRoute(storyId))
                },
                onCreateStory = {
                    navController.navigate(Screen.CreateStory.route)
                },
                onClubClick = { clubId ->
                    navController.navigate(Screen.ClubProfile.createRoute(clubId))
                },
                onClubsClick = {
                    navController.navigate(Screen.Clubs.route)
                },
                onCompleteProfileClick = {
                    navController.navigate(Screen.Profile.route) {
                        launchSingleTop = true
                    }
                },
                onOpenPremium = {
                    navController.navigate(Screen.Premium.route)
                }
            )
        }

        composable(Screen.SocialFeed.route) {
            SocialFeedScreen(
                viewModel = viewModel,
                onPostClick = { postId -> navController.navigate(Screen.PostDetail.createRoute(postId)) },
                onStoryClick = { storyId -> navController.navigate(Screen.StoryViewer.createRoute(storyId)) },
                onAuthorClick = { userId -> navController.navigate(Screen.UserProfile.createRoute(userId)) },
                onSharePost = { postId -> navController.navigate(Screen.ShareToChat.createRoute("post", postId)) },
                onCreatePost = { navController.navigate(Screen.CreatePost.route) },
                onCreateStory = { navController.navigate(Screen.CreateStory.route) }
            )
        }

        // 4. Discover Screen with optional preselected query
        composable(
            route = Screen.Discover.route + "?category={category}",
            arguments = listOf(
                navArgument("category") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val preselectedCategory = backStackEntry.arguments?.getString("category")
            DiscoverScreen(
                viewModel = viewModel,
                preselectedCategory = preselectedCategory,
                onEventClick = { eventId ->
                    navController.navigate(Screen.EventDetail.createRoute(eventId))
                },
                onVenueClick = { venueId ->
                    navController.navigate(Screen.VenueDetail.createRoute(venueId))
                }
            )
        }

        // 5. Event Detail Screen
        composable(
            route = Screen.EventDetail.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId") ?: ""
            EventDetailScreen(
                viewModel = viewModel,
                eventId = eventId,
                onBackClick = { navController.popBackStack() },
                onNavigateToChat = { chatRoomId ->
                    navController.navigate(Screen.ChatDetail.createRoute(chatRoomId))
                },
                onShareEvent = { eventId ->
                    navController.navigate(Screen.ShareToChat.createRoute("event", eventId))
                },
                onReportEvent = { eventId ->
                    navController.navigate(Screen.Report.createRoute("Event", eventId))
                },
                onOpenPremium = {
                    navController.navigate(Screen.Premium.route)
                },
                onNavigateToMotorRideLive = { liveEventId ->
                    navController.navigate(Screen.MotorRideLive.createRoute(liveEventId))
                },
                onNavigateToFootActivityLive = { liveEventId ->
                    navController.navigate(Screen.FootActivityLive.createRoute(liveEventId))
                }
            )
        }

        composable(Screen.CreateMotorRide.route) {
            CreateMotorRideScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onSuccessNav = { createdEventId ->
                    navController.navigate(Screen.EventDetail.createRoute(createdEventId)) {
                        popUpTo(Screen.CreateMotorRide.route) { inclusive = true }
                    }
                },
                onOpenPremium = {
                    navController.navigate(Screen.Premium.route)
                }
            )
        }

        composable(
            route = Screen.MotorRideLive.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { backStackEntry ->
            MotorRideLiveScreen(
                viewModel = viewModel,
                eventId = backStackEntry.arguments?.getString("eventId").orEmpty(),
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.CreateFootActivity.route) {
            CreateFootActivityScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onSuccessNav = { createdEventId ->
                    navController.navigate(Screen.EventDetail.createRoute(createdEventId)) {
                        popUpTo(Screen.CreateFootActivity.route) { inclusive = true }
                    }
                },
                onOpenPremium = {
                    navController.navigate(Screen.Premium.route)
                }
            )
        }

        composable(
            route = Screen.FootActivityLive.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { backStackEntry ->
            FootActivityLiveScreen(
                viewModel = viewModel,
                eventId = backStackEntry.arguments?.getString("eventId").orEmpty(),
                onBackClick = { navController.popBackStack() }
            )
        }

        // 6. Create Event Screen
        composable(Screen.CreateEvent.route) {
            CreateEventScreen(
                viewModel = viewModel,
                onSuccessNav = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.CreateEvent.route) { inclusive = true }
                    }
                },
                onOpenPremium = {
                    navController.navigate(Screen.Premium.route)
                },
                onNavigateToMotorRide = {
                    navController.navigate(Screen.CreateMotorRide.route)
                },
                onNavigateToFootActivity = {
                    navController.navigate(Screen.CreateFootActivity.route)
                }
            )
        }

        // 7. Teams Screen
        composable(
            route = Screen.Teams.route + "?create={create}",
            arguments = listOf(navArgument("create") {
                type = NavType.BoolType
                defaultValue = false
            })
        ) { backStackEntry ->
            TeamsScreen(
                viewModel = viewModel,
                openCreateOnLaunch = backStackEntry.arguments?.getBoolean("create") == true,
                onTeamClick = { teamId ->
                    navController.navigate(Screen.TeamDetail.createRoute(teamId))
                }
            )
        }

        // 8. Team Detail Screen
        composable(
            route = Screen.TeamDetail.route,
            arguments = listOf(navArgument("teamId") { type = NavType.StringType })
        ) { backStackEntry ->
            val teamId = backStackEntry.arguments?.getString("teamId") ?: ""
            TeamDetailScreen(
                viewModel = viewModel,
                teamId = teamId,
                onBackClick = { navController.popBackStack() },
                onNavigateToChat = { chatRoomId ->
                    navController.navigate(Screen.ChatDetail.createRoute(chatRoomId))
                }
            )
        }

        // 9. Venues Screen
        composable(Screen.Venues.route) {
            VenuesScreen(
                viewModel = viewModel,
                onVenueClick = { venueId ->
                    navController.navigate(Screen.VenueDetail.createRoute(venueId))
                }
            )
        }

        composable(Screen.AdvancedSearch.route) {
            AdvancedSearchScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onUserClick = { navController.navigate(Screen.UserProfile.createRoute(it)) },
                onEventClick = { navController.navigate(Screen.EventDetail.createRoute(it)) },
                onClubClick = { navController.navigate(Screen.ClubProfile.createRoute(it)) },
                onVenueClick = { navController.navigate(Screen.VenueDetail.createRoute(it)) }
            )
        }

        // 10. Venue Detail Screen
        composable(
            route = Screen.VenueDetail.route,
            arguments = listOf(navArgument("venueId") { type = NavType.StringType })
        ) { backStackEntry ->
            val venueId = backStackEntry.arguments?.getString("venueId") ?: ""
            VenueDetailScreen(
                viewModel = viewModel,
                venueId = venueId,
                onBackClick = { navController.popBackStack() },
                onReserveClick = { venId, slotId, strTime, edTime, prc ->
                    navController.navigate(Screen.Reservation.createRoute(venId, slotId, strTime, edTime, prc))
                },
                onReportVenue = { venueId ->
                    navController.navigate(Screen.Report.createRoute("Venue", venueId))
                },
                onOpenTeams = {
                    navController.navigate(Screen.Teams.route)
                }
            )
        }

        // 11. Reservation Screen
        composable(
            route = Screen.Reservation.route,
            arguments = listOf(
                navArgument("venueId") { type = NavType.StringType },
                navArgument("slotId") { type = NavType.StringType },
                navArgument("startTime") { type = NavType.StringType },
                navArgument("endTime") { type = NavType.StringType },
                navArgument("price") { type = NavType.FloatType }
            )
        ) { bse ->
            val venueId = bse.arguments?.getString("venueId") ?: ""
            val slotId = bse.arguments?.getString("slotId") ?: ""
            val startTime = bse.arguments?.getString("startTime") ?: ""
            val endTime = bse.arguments?.getString("endTime") ?: ""
            val price = bse.arguments?.getFloat("price")?.toDouble() ?: 0.0

            ReservationScreen(
                viewModel = viewModel,
                venueId = venueId,
                slotId = slotId,
                startTime = startTime,
                endTime = endTime,
                price = price,
                onBackClick = { navController.popBackStack() },
                onSubmitSuccessNav = {
                    navController.navigate(Screen.Profile.route) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }

        // 12. Profile Screen
        composable(
            route = Screen.ReservationDetail.route,
            arguments = listOf(navArgument("reservationId") { type = NavType.StringType })
        ) { backStackEntry ->
            ReservationDetailScreen(
                viewModel = viewModel,
                reservationId = backStackEntry.arguments?.getString("reservationId").orEmpty(),
                onBackClick = { navController.popBackStack() }
            )
        }

        // 12. Profile Screen
        composable(Screen.Profile.route) {
            ProfileScreen(
                viewModel = viewModel,
                onLogoutSuccess = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onOpenVenueOwnerDashboard = {
                    navController.navigate(Screen.VenueOwnerDashboard.route)
                },
                onOpenAdminVenueReview = {
                    navController.navigate(Screen.AdminVenueReview.route)
                },
                onCreatePost = {
                    navController.navigate(Screen.CreatePost.route)
                },
                onCreateStory = {
                    navController.navigate(Screen.CreateStory.route)
                },
                onStoryClick = { storyId ->
                    navController.navigate(Screen.StoryViewer.createRoute(storyId))
                },
                onOpenPrivacySettings = {
                    navController.navigate(Screen.PrivacySettings.route)
                },
                onOpenNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onOpenFollowRequests = {
                    navController.navigate(Screen.FollowRequests.route)
                },
                onOpenBlockedUsers = {
                    navController.navigate(Screen.BlockedUsers.route)
                },
                onOpenBadges = {
                    navController.navigate(Screen.Gamification.route)
                },
                onOpenFavorites = { navController.navigate(Screen.Favorites.route) },
                onOpenTrustCenter = { navController.navigate(Screen.TrustCenter.route) },
                onOpenPremium = {
                    navController.navigate(Screen.Premium.route)
                },
                onOpenProfileEdit = {
                    navController.navigate(Screen.ProfileEdit.route)
                },
                onOpenSettings = {
                    navController.navigate(Screen.ProfileSettings.route)
                },
                onOpenReservationDetail = { reservationId ->
                    navController.navigate(Screen.ReservationDetail.createRoute(reservationId))
                },
                onOpenConnections = { userId, mode ->
                    navController.navigate(Screen.SocialConnections.createRoute(userId, mode))
                }
            )
        }

        composable(Screen.ProfileEdit.route) {
            ProfileEditScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.ProfileSettings.route) {
            ProfileSettingsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onOpenProfileEdit = { navController.navigate(Screen.ProfileEdit.route) },
                onOpenNotifications = { navController.navigate(Screen.Notifications.route) },
                onOpenPremium = { navController.navigate(Screen.Premium.route) },
                onOpenBadges = { navController.navigate(Screen.Gamification.route) },
                onOpenFavorites = { navController.navigate(Screen.Favorites.route) },
                onOpenTrustCenter = { navController.navigate(Screen.TrustCenter.route) },
                onOpenPrivacySettings = { navController.navigate(Screen.PrivacySettings.route) },
                onOpenFollowRequests = { navController.navigate(Screen.FollowRequests.route) },
                onOpenBlockedUsers = { navController.navigate(Screen.BlockedUsers.route) },
                onOpenVenueOwnerDashboard = { navController.navigate(Screen.VenueOwnerDashboard.route) },
                onOpenAdminVenueReview = { navController.navigate(Screen.AdminVenueReview.route) },
                onLogoutSuccess = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Favorites.route) {
            FavoritesScreen(viewModel, { navController.popBackStack() }, { navController.navigate(Screen.ClubProfile.createRoute(it)) }, { navController.navigate(Screen.VenueDetail.createRoute(it)) })
        }
        composable(Screen.TrustCenter.route) { TrustCenterScreen(viewModel) { navController.popBackStack() } }
        composable(route = Screen.ClubCalendar.route, arguments = listOf(navArgument("clubId"){type=NavType.StringType}, navArgument("canManage"){type=NavType.BoolType})) { entry ->
            ClubCalendarScreen(viewModel, entry.arguments?.getString("clubId").orEmpty(), entry.arguments?.getBoolean("canManage") ?: false) { navController.popBackStack() }
        }

        composable(Screen.Gamification.route) {
            GamificationScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Premium.route) {
            PremiumPlansScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.CreatePost.route) {
            CreatePostScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onCreated = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.CreatePost.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.CreateStory.route) {
            CreateStoryScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onCreated = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.CreateStory.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.PrivacySettings.route) {
            PrivacySettingsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.PostDetail.route,
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) { backStackEntry ->
            PostDetailScreen(
                viewModel = viewModel,
                postId = backStackEntry.arguments?.getString("postId").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onEventClick = { eventId -> navController.navigate(Screen.EventDetail.createRoute(eventId)) },
                onAuthorClick = { userId -> navController.navigate(Screen.UserProfile.createRoute(userId)) },
                onSharePost = { id -> navController.navigate(Screen.ShareToChat.createRoute("post", id)) },
                onReportPost = { id -> navController.navigate(Screen.Report.createRoute("Post", id)) },
                onReportComment = { id -> navController.navigate(Screen.Report.createRoute("PostComment", id)) }
            )
        }

        composable(
            route = Screen.ShareToChat.route,
            arguments = listOf(
                navArgument("targetType") { type = NavType.StringType },
                navArgument("targetId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            ShareToChatScreen(
                targetType = backStackEntry.arguments?.getString("targetType").orEmpty(),
                targetId = backStackEntry.arguments?.getString("targetId").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onShared = { chatRoomId ->
                    navController.navigate(Screen.ChatDetail.createRoute(chatRoomId)) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }

        composable(
            route = Screen.StoryViewer.route,
            arguments = listOf(navArgument("storyId") { type = NavType.StringType })
        ) { backStackEntry ->
            StoryViewerScreen(
                viewModel = viewModel,
                storyId = backStackEntry.arguments?.getString("storyId").orEmpty(),
                onClose = { navController.popBackStack() }
            )
        }

        composable(Screen.FollowRequests.route) {
            FollowRequestsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.BlockedUsers.route) {
            BlockedUsersScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Notifications.route) {
            NotificationsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onOpenFollowRequests = { navController.navigate(Screen.FollowRequests.route) },
                onOpenChats = { navController.navigate(Screen.Chats.route) },
                onOpenClubs = { navController.navigate(Screen.Clubs.route) },
                onOpenEvents = { navController.navigate(Screen.Discover.route) },
                onOpenReservations = { navController.navigate(Screen.Profile.route) },
                onNavigate = { navController.navigate(it) }
            )
        }

        composable(
            route = Screen.Report.route,
            arguments = listOf(
                navArgument("targetType") { type = NavType.StringType },
                navArgument("targetId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            ReportScreen(
                viewModel = viewModel,
                targetType = backStackEntry.arguments?.getString("targetType").orEmpty(),
                targetId = backStackEntry.arguments?.getString("targetId").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onSubmitted = { navController.popBackStack() }
            )
        }

        composable(Screen.Clubs.route) {
            ClubsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onClubClick = { clubId -> navController.navigate(Screen.ClubProfile.createRoute(clubId)) },
                onOpenPremium = { navController.navigate(Screen.Premium.route) }
            )
        }

        composable(
            route = Screen.ClubProfile.route,
            arguments = listOf(navArgument("clubId") { type = NavType.StringType })
        ) { backStackEntry ->
            ClubProfileScreen(
                viewModel = viewModel,
                clubId = backStackEntry.arguments?.getString("clubId").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onOpenChat = { chatRoomId -> navController.navigate(Screen.ChatDetail.createRoute(chatRoomId)) },
                onOpenPremium = { navController.navigate(Screen.Premium.route) },
                onOpenCalendar = { clubId, canManage -> navController.navigate(Screen.ClubCalendar.createRoute(clubId, canManage)) },
                onReportClub = { clubId -> navController.navigate(Screen.Report.createRoute("Club", clubId)) }
            )
        }

        composable(
            route = Screen.UserProfileByUsername.route,
            arguments = listOf(navArgument("username") { type = NavType.StringType })
        ) { backStackEntry ->
            UserProfileByUsernameScreen(
                viewModel = viewModel,
                username = backStackEntry.arguments?.getString("username").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onOpenChat = { chatRoomId -> navController.navigate(Screen.ChatDetail.createRoute(chatRoomId)) },
                onReportUser = { id -> navController.navigate(Screen.Report.createRoute("User", id)) }
            )
        }

        composable(
            route = Screen.UserProfile.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { backStackEntry ->
            UserProfileScreen(
                viewModel = viewModel,
                userId = backStackEntry.arguments?.getString("userId").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onOpenChat = { chatRoomId -> navController.navigate(Screen.ChatDetail.createRoute(chatRoomId)) },
                onReportUser = { id -> navController.navigate(Screen.Report.createRoute("User", id)) },
                onStoryClick = { storyId -> navController.navigate(Screen.StoryViewer.createRoute(storyId)) },
                onOpenConnections = { id, mode -> navController.navigate(Screen.SocialConnections.createRoute(id, mode)) }
            )
        }

        composable(Screen.VenueOwnerDashboard.route) {
            VenueOwnerDashboardScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onVenueClick = { venueId ->
                    navController.navigate(Screen.VenueDetail.createRoute(venueId))
                },
                onReservationClick = { reservationId ->
                    navController.navigate(Screen.ReservationDetail.createRoute(reservationId))
                }
            )
        }

        composable(
            route = Screen.SocialConnections.route,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            SocialConnectionsScreen(
                viewModel = viewModel,
                userId = backStackEntry.arguments?.getString("userId").orEmpty(),
                mode = backStackEntry.arguments?.getString("mode").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onUserClick = { navController.navigate(Screen.UserProfile.createRoute(it)) }
            )
        }

        composable(Screen.AdminVenueReview.route) {
            AdminVenueReviewScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onOpenVenue = { venueId ->
                    navController.navigate(Screen.VenueDetail.createRoute(venueId))
                }
            )
        }

        // 13. Chats Screen
        composable(Screen.Chats.route) {
            ChatsScreen(
                onNavigateToChat = { chatRoomId ->
                    navController.navigate(Screen.ChatDetail.createRoute(chatRoomId))
                }
            )
        }

        // 14. Chat Detail Screen
        composable(
            route = Screen.ChatDetail.route,
            arguments = listOf(navArgument("chatRoomId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatRoomId = backStackEntry.arguments?.getString("chatRoomId") ?: ""
            ChatDetailScreen(
                chatRoomId = chatRoomId,
                onBackClick = { navController.popBackStack() },
                onNavigateToInfo = { id ->
                    navController.navigate(Screen.ChatRoomInfo.createRoute(id))
                }
            )
        }

        // 15. Chat Room Info Screen
        composable(
            route = Screen.ChatRoomInfo.route,
            arguments = listOf(navArgument("chatRoomId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatRoomId = backStackEntry.arguments?.getString("chatRoomId") ?: ""
            ChatRoomInfoScreen(
                chatRoomId = chatRoomId,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

data class BottomNavItem(
    val title: String,
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

data class ContextualFabAction(
    val label: String,
    val route: String,
    val icon: ImageVector,
    val alwaysShowLabel: Boolean = true
)

fun contextualFabAction(route: String): ContextualFabAction? {
    val routeKey = route.substringBefore("?")
    return when (routeKey) {
        Screen.Home.route -> ContextualFabAction("Etkinlik oluştur", Screen.CreateEvent.route, Icons.Default.Event)
        Screen.Discover.route -> ContextualFabAction("Etkinlik oluştur", Screen.CreateEvent.route, Icons.Default.Event)
        Screen.SocialFeed.route -> ContextualFabAction("Gönderi paylaş", Screen.CreatePost.route, Icons.Default.Edit)
        Screen.Teams.route -> ContextualFabAction("Takım oluştur", Screen.Teams.route, Icons.Default.Groups)
        Screen.Venues.route -> ContextualFabAction("Saha oluştur", Screen.VenueOwnerDashboard.route, Icons.Default.Storefront)
        Screen.Profile.route -> ContextualFabAction("Profili düzenle", Screen.ProfileEdit.route, Icons.Default.Edit)
        else -> null
    }
}
