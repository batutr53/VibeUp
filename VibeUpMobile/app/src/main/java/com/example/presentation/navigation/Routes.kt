package com.example.presentation.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    object Home : Screen("home")
    object Discover : Screen("discover")
    object AdvancedSearch : Screen("advanced_search")
    object SocialFeed : Screen("social_feed")
    object CreateEvent : Screen("create_event")
    object CreateMotorRide : Screen("create_motor_ride")
    object CreateFootActivity : Screen("create_foot_activity")
    object MotorRideLive : Screen("motor_ride_live/{eventId}") {
        fun createRoute(eventId: String) = "motor_ride_live/$eventId"
    }
    object FootActivityLive : Screen("foot_activity_live/{eventId}") {
        fun createRoute(eventId: String) = "foot_activity_live/$eventId"
    }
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
    object ReservationDetail : Screen("reservation_detail/{reservationId}") {
        fun createRoute(reservationId: String) = "reservation_detail/$reservationId"
    }
    object Profile : Screen("profile")
    object ProfileSettings : Screen("profile_settings")
    object ProfileEdit : Screen("profile_edit")
    object Gamification : Screen("gamification")
    object Favorites : Screen("favorites")
    object TrustCenter : Screen("trust_center")
    object Premium : Screen("premium")
    object CreatePost : Screen("create_post")
    object CreateStory : Screen("create_story")
    object PrivacySettings : Screen("privacy_settings")
    object PostDetail : Screen("post_detail/{postId}") {
        fun createRoute(postId: String) = "post_detail/$postId"
    }
    object StoryViewer : Screen("story_viewer/{storyId}") {
        fun createRoute(storyId: String) = "story_viewer/$storyId"
    }
    object ShareToChat : Screen("share_to_chat/{targetType}/{targetId}") {
        fun createRoute(targetType: String, targetId: String) = "share_to_chat/$targetType/$targetId"
    }
    object FollowRequests : Screen("follow_requests")
    object BlockedUsers : Screen("blocked_users")
    object SocialConnections : Screen("social_connections/{userId}/{mode}") {
        fun createRoute(userId: String, mode: String) = "social_connections/$userId/$mode"
    }
    object Notifications : Screen("notifications")
    object Report : Screen("report/{targetType}/{targetId}") {
        fun createRoute(targetType: String, targetId: String) = "report/$targetType/$targetId"
    }
    object Clubs : Screen("clubs")
    object ClubProfile : Screen("club_profile/{clubId}") {
        fun createRoute(clubId: String) = "club_profile/$clubId"
    }
    object ClubCalendar : Screen("club_calendar/{clubId}/{canManage}") {
        fun createRoute(clubId: String, canManage: Boolean) = "club_calendar/$clubId/$canManage"
    }
    object UserProfile : Screen("user_profile/{userId}") {
        fun createRoute(userId: String) = "user_profile/$userId"
    }
    object UserProfileByUsername : Screen("user_by_username/{username}") {
        fun createRoute(username: String) = "user_by_username/$username"
    }
    object VenueOwnerDashboard : Screen("venue_owner_dashboard")
    object AdminVenueReview : Screen("admin_venue_review")
    
    // Modern Chat system screens
    object Chats : Screen("chats")
    object ChatDetail : Screen("chat_detail/{chatRoomId}") {
        fun createRoute(chatRoomId: String) = "chat_detail/$chatRoomId"
    }
    object ChatRoomInfo : Screen("chat_info/{chatRoomId}") {
        fun createRoute(chatRoomId: String) = "chat_info/$chatRoomId"
    }
}
