package com.example.presentation.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    object Home : Screen("home")
    object Discover : Screen("discover")
    object CreateEvent : Screen("create_event")
    object Teams : Screen("teams")
    object TeamDetail : Screen("team_detail/{teamId}") {
        fun createRoute(teamId: String) = "team_detail/$teamId"
    }
    object Venues : Screen("venues")
    object VenueDetail : Screen("venue_detail/{venueId}") {
        fun createRoute(venueId: String) = "venue_detail/$venueId"
    }
    object EventDetail : Screen("event_detail/{eventId}") {
        fun createRoute(eventId: String) = "event_detail/$eventId"
    }
    object Reservation : Screen("reservation/{venueId}/{slotId}/{startTime}/{endTime}/{price}") {
        fun createRoute(venueId: String, slotId: String, startTime: String, endTime: String, price: Double) =
            "reservation/$venueId/$slotId/$startTime/$endTime/$price"
    }
    object Profile : Screen("profile")
    object VenueOwnerDashboard : Screen("venue_owner_dashboard")
    
    // Modern Chat system screens
    object Chats : Screen("chats")
    object ChatDetail : Screen("chat_detail/{chatRoomId}") {
        fun createRoute(chatRoomId: String) = "chat_detail/$chatRoomId"
    }
    object ChatRoomInfo : Screen("chat_info/{chatRoomId}") {
        fun createRoute(chatRoomId: String) = "chat_info/$chatRoomId"
    }
}
