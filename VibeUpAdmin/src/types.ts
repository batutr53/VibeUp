export type ApiResponse<T> = {
  success: boolean;
  message: string;
  data: T | null;
  errors?: string[] | null;
};

export type PagedResponse<T> = {
  items: T[];
  page: number;
  pageSize: number;
  totalCount: number;
  totalPages: number;
  hasNextPage: boolean;
  hasPreviousPage: boolean;
};

export type User = {
  id: string;
  fullName: string;
  firstName?: string;
  lastName?: string;
  username?: string | null;
  email: string;
  phone: string;
  avatarUrl?: string | null;
  city?: string;
  district?: string | null;
  trustScore: number;
  rating: number;
  joinedEventCount: number;
  createdEventCount: number;
  followerCount?: number;
  followingCount?: number;
  friendCount?: number;
  postCount?: number;
  storyCount?: number;
  role?: string;
  isEmailVerified?: boolean;
  isPhoneVerified?: boolean;
  isOnboardingCompleted?: boolean;
  profileCompletionPercent?: number;
};

export type AuthResponse = {
  accessToken: string;
  refreshToken: string;
  expiresAt: string;
  user: User;
  requiresVerification?: boolean;
  verificationChannel?: string;
};

export type MotorRideRestStopItem = {
  id: string;
  orderIndex: number;
  name: string;
  latitude: number;
  longitude: number;
  geofenceRadiusMeters: number;
};

export type MotorRideDetailItem = {
  id: string;
  eventId: string;
  maxRiders: number;
  maxTotalPeople: number;
  sessionStatus: string;
  startLabel: string;
  endLabel: string;
  totalDistanceKm: number;
  estimatedDurationMinutes: number;
  restStops: MotorRideRestStopItem[];
};

export type EventItem = {
  id: string;
  title: string;
  categoryName: string;
  categoryIconName: string;
  organizerName: string;
  organizerRating: number;
  coverImageUrl?: string | null;
  city: string;
  district: string;
  locationName: string;
  latitude?: number;
  longitude?: number;
  startDate: string;
  endDate: string;
  maxParticipants: number;
  currentParticipants: number;
  remainingParticipantCount: number;
  pricePerPerson: number;
  requiresApproval: boolean;
  level: string;
  status: string;
  waitlistCount?: number;
  motorRideDetails?: MotorRideDetailItem | null;
  footActivityDetails?: FootActivityDetailItem | null;
};

export type VenueItem = {
  id: string;
  name: string;
  type: string;
  city: string;
  district: string;
  address: string;
  latitude?: number;
  longitude?: number;
  imageUrl?: string | null;
  rating: number;
  pricePerHour: number;
  hasAvailableSlotToday: boolean;
  distanceKm?: number | null;
  approvalStatus: string;
  isVerified: boolean;
  hasOwnershipProof: boolean;
  ownershipProofUrl?: string | null;
  ownershipProofDocumentType?: string | null;
  ownershipProofExpiresAt?: string | null;
  verificationNote?: string | null;
};

export type Reservation = {
  id: string;
  venueId: string;
  venueName: string;
  slotId: string;
  eventId?: string | null;
  startTime: string;
  endTime: string;
  totalAmount: number;
  depositAmount: number;
  remainingAmount: number;
  status: string;
  paymentStatus: string;
};

export type PostMedia = {
  id: string;
  type: string;
  url: string;
  thumbnailUrl?: string | null;
  displayOrder: number;
};

export type Post = {
  id: string;
  authorUserId: string;
  authorFullName: string;
  authorAvatarUrl?: string | null;
  eventId?: string | null;
  eventTitle?: string | null;
  clubId?: string | null;
  clubName?: string | null;
  text: string;
  visibility: string;
  likeCount: number;
  commentCount: number;
  shareCount: number;
  saveCount: number;
  media: PostMedia[];
  createdAt: string;
};

export type PostComment = {
  id: string;
  postId: string;
  userId: string;
  fullName: string;
  avatarUrl?: string | null;
  text: string;
  parentCommentId?: string | null;
  createdAt: string;
};

export type PostLikeUser = {
  userId: string;
  fullName: string;
  avatarUrl?: string | null;
  relationshipStatus: string;
  likedAt: string;
};

export type Club = {
  id: string;
  ownerUserId: string;
  name: string;
  slug: string;
  description: string;
  avatarUrl?: string | null;
  coverImageUrl?: string | null;
  visibility: string;
  followerCount: number;
  memberCount: number;
  chatRoomId?: string | null;
  isFollowedByCurrentUser: boolean;
  isMember: boolean;
};

export type Complaint = {
  id: string;
  reporterUserId: string;
  reporterFullName: string;
  reporterAvatarUrl?: string | null;
  targetType: string;
  targetUserId?: string | null;
  eventId?: string | null;
  venueId?: string | null;
  postId?: string | null;
  postCommentId?: string | null;
  clubId?: string | null;
  chatRoomId?: string | null;
  chatMessageId?: string | null;
  reason: string;
  description: string;
  status: string;
  targetSummary: string;
  createdAt: string;
  updatedAt?: string | null;
};

export type AdminAuditLog = {
  id: string;
  adminUserId: string;
  adminFullName: string;
  action: string;
  targetType: string;
  targetId?: string | null;
  summary: string;
  reason?: string | null;
  metadataJson?: string | null;
  createdAt: string;
};

export type Review = {
  id: string;
  reviewerUserId: string;
  reviewerName: string;
  reviewedUserId?: string | null;
  reviewedUserName?: string | null;
  venueId?: string | null;
  venueName?: string | null;
  eventId?: string | null;
  eventTitle?: string | null;
  rating: number;
  comment: string;
  createdAt: string;
};

export type AdminPostComment = PostComment & {
  postAuthorName?: string | null;
  postTextPreview?: string | null;
};

export type AdminMotorRideStats = {
  totalMotorEvents: number;
  activeRides: number;
  scheduledRides: number;
  completedRides: number;
  cancelledRides: number;
};

export type FootActivityRestStopItem = {
  id: string;
  orderIndex: number;
  name: string;
  latitude: number;
  longitude: number;
  geofenceRadiusMeters: number;
  plannedArrivalOffsetMinutes?: number | null;
  minStopDurationMinutes: number;
  facilities: string[];
};

export type FootActivityDetailItem = {
  id: string;
  eventId: string;
  mode: string;
  maxParticipants: number;
  minGroupSizeToStart: number;
  paceLevel: string;
  safetyBriefingRequired: boolean;
  rulesMarkdown: string;
  startLatitude: number;
  startLongitude: number;
  startLabel: string;
  endLatitude: number;
  endLongitude: number;
  endLabel: string;
  routePolyline?: string | null;
  totalDistanceKm: number;
  estimatedDurationMinutes: number;
  sessionStatus: string;
  sessionStartedAt?: string | null;
  sessionCompletedAt?: string | null;
  restStops: FootActivityRestStopItem[];
};

export type AdminFootActivityStats = {
  totalFootEvents: number;
  activeSessions: number;
  scheduledSessions: number;
  completedSessions: number;
  cancelledSessions: number;
  walkEvents: number;
  runEvents: number;
};

export type FootActivityParticipantProfile = {
  id: string;
  participantId: string;
  userId: string;
  fullName: string;
  fitnessLevel: string;
  preferredPace: string;
  emergencyContact?: string | null;
  medicalNotes?: string | null;
  gearConfirmed: boolean;
  briefingAcknowledged: boolean;
  lastLatitude?: number | null;
  lastLongitude?: number | null;
  lastLocationAt?: string | null;
  currentRestStopId?: string | null;
  hasReachedEnd: boolean;
};

export type FootActivityLiveParticipant = {
  userId: string;
  fullName: string;
  avatarUrl?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  lastLocationAt?: string | null;
  currentRestStopId?: string | null;
  currentRestStopName?: string | null;
  hasReachedEnd: boolean;
  fitnessLevel: string;
};

export type FootActivityLiveStatus = {
  eventId: string;
  sessionStatus: string;
  sessionStartedAt?: string | null;
  approvedParticipantCount: number;
  atRestStopCount: number;
  completedCount: number;
  detail: FootActivityDetailItem;
  participants: FootActivityLiveParticipant[];
};

export type FootActivityLocationPing = {
  id: string;
  userId: string;
  fullName: string;
  latitude: number;
  longitude: number;
  speedKmh?: number | null;
  accuracyMeters?: number | null;
  recordedAt: string;
};

export type FootActivityGeofenceEvent = {
  id: string;
  userId: string;
  fullName: string;
  restStopId?: string | null;
  restStopName?: string | null;
  eventType: string;
  latitude: number;
  longitude: number;
  occurredAt: string;
};

export type MotorRideParticipantProfile = {
  id: string;
  participantId: string;
  userId: string;
  fullName: string;
  motorcycleBrand: string;
  motorcycleModel: string;
  engineCc: number;
  bikeType: string;
  pillionCount: number;
  pillionNames?: string | null;
  experienceYears: number;
  hasIntercom: boolean;
  gearConfirmed: boolean;
  briefingAcknowledged: boolean;
  lastLatitude?: number | null;
  lastLongitude?: number | null;
  lastLocationAt?: string | null;
  currentRestStopId?: string | null;
  hasReachedEnd: boolean;
};

export type MotorRideLiveParticipant = {
  userId: string;
  fullName: string;
  avatarUrl?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  lastLocationAt?: string | null;
  currentRestStopId?: string | null;
  currentRestStopName?: string | null;
  hasReachedEnd: boolean;
  engineCc: number;
  bikeType: string;
};

export type MotorRideLiveStatus = {
  eventId: string;
  sessionStatus: string;
  sessionStartedAt?: string | null;
  approvedRiderCount: number;
  atRestStopCount: number;
  completedCount: number;
  detail: {
    startLatitude: number;
    startLongitude: number;
    endLatitude: number;
    endLongitude: number;
    startLabel: string;
    endLabel: string;
    sessionStatus: string;
    routePolyline?: string | null;
    restStops: MotorRideRestStopItem[];
  };
  participants: MotorRideLiveParticipant[];
};

export type MotorRideLocationPing = {
  id: string;
  userId: string;
  fullName: string;
  latitude: number;
  longitude: number;
  speedKmh?: number | null;
  accuracyMeters?: number | null;
  recordedAt: string;
};

export type MotorRideGeofenceEvent = {
  id: string;
  userId: string;
  fullName: string;
  restStopId?: string | null;
  restStopName?: string | null;
  eventType: string;
  latitude: number;
  longitude: number;
  occurredAt: string;
};

export type AdminPage = "dashboard" | "users" | "venues" | "events" | "motorRides" | "footActivities" | "reservations" | "payments" | "trust" | "social" | "complaints" | "audit" | "clubs" | "reviews" | "premium" | "catalog";

export type AdminPaymentTransaction = { id:string; reservationId:string; venueName:string; userFullName:string; amount:number; status:string; provider:string; providerTransactionId?:string|null; providerOrderId?:string|null; providerResponseJson?:string|null; failureReason?:string|null; createdAt:string };
export type AdminPaymentDetail = { transaction:AdminPaymentTransaction; reservationStatus:string; paymentStatus:string; totalAmount:number; refundedAmount:number; relatedTransactions:AdminPaymentTransaction[]; reservationHistory:{operationType:string;note:string;previousStatus?:string|null;newStatus?:string|null;createdAt:string}[] };
export type TrustScoreAppeal = { id:string; userId:string; userFullName:string; reason:string; status:string; adminNote?:string|null; createdAt:string; reviewedAt?:string|null };

export type AdminCategory = {
  id: string;
  name: string;
  slug: string;
  type: string;
  iconName: string;
  displayOrder: number;
  isActive: boolean;
};

export type CreateCategoryPayload = {
  name: string;
  slug?: string;
  type: string;
  iconName: string;
  displayOrder?: number;
  isActive?: boolean;
};

export type UpdateCategoryPayload = {
  name?: string;
  slug?: string;
  type?: string;
  iconName?: string;
  displayOrder?: number;
  isActive?: boolean;
};

export type PremiumSubscription = {
  code: string;
  name: string;
  status: string;
  startedAt: string;
  endsAt?: string | null;
};

export type PremiumPurchase = {
  id: string;
  purchaseType: string;
  status: string;
  amount: number;
  currency: string;
  startsAt?: string | null;
  endsAt?: string | null;
};

export type LoadState = "idle" | "loading" | "success" | "error";
