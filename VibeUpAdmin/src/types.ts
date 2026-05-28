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

export type AdminPage = "dashboard" | "users" | "venues" | "events" | "reservations";

export type LoadState = "idle" | "loading" | "success" | "error";
