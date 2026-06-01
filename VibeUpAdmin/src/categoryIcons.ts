export type CategoryIconOption = {
  id: string;
  label: string;
  group: string;
};

export const categoryIconGroups = [
  "Spor",
  "Fitness & Açık Hava",
  "Sosyal & Buluşma",
  "Yeme-İçme",
  "Eğlence & Kültür",
  "Doğa & Gezi",
  "Eğitim & İş",
  "Alışveriş",
  "Sağlık & Wellness",
  "Genel"
] as const;

export const categoryIconOptions: CategoryIconOption[] = [
  // Spor
  { id: "sports_soccer", label: "Futbol", group: "Spor" },
  { id: "sports_volleyball", label: "Voleybol", group: "Spor" },
  { id: "sports_basketball", label: "Basketbol", group: "Spor" },
  { id: "sports_tennis", label: "Tenis", group: "Spor" },
  { id: "sports_handball", label: "Hentbol", group: "Spor" },
  { id: "sports_martial_arts", label: "Dövüş Sanatları", group: "Spor" },
  { id: "sports_mma", label: "MMA", group: "Spor" },
  { id: "sports_golf", label: "Golf", group: "Spor" },
  { id: "sports_cricket", label: "Kriket", group: "Spor" },
  { id: "sports_hockey", label: "Hokey", group: "Spor" },
  { id: "sports_football", label: "Amerikan Futbolu", group: "Spor" },
  { id: "sports_baseball", label: "Beyzbol", group: "Spor" },
  { id: "sports_rugby", label: "Rugby", group: "Spor" },
  { id: "sports_gymnastics", label: "Jimnastik", group: "Spor" },
  { id: "sports_kabaddi", label: "Kabaddi", group: "Spor" },
  { id: "table_restaurant", label: "Masa Tenisi", group: "Spor" },
  { id: "two_wheeler", label: "Motor / Motosiklet", group: "Fitness & Açık Hava" },
  { id: "sports_esports", label: "E-Spor", group: "Spor" },
  { id: "sports_motorsports", label: "Motor Sporları", group: "Spor" },
  { id: "casino", label: "Bilardo / Oyun", group: "Spor" },

  // Fitness & Açık Hava
  { id: "fitness_center", label: "Fitness", group: "Fitness & Açık Hava" },
  { id: "pool", label: "Yüzme", group: "Fitness & Açık Hava" },
  { id: "directions_run", label: "Koşu", group: "Fitness & Açık Hava" },
  { id: "directions_walk", label: "Yürüyüş", group: "Fitness & Açık Hava" },
  { id: "directions_bike", label: "Bisiklet", group: "Fitness & Açık Hava" },
  { id: "hiking", label: "Trekking", group: "Fitness & Açık Hava" },
  { id: "skating", label: "Paten / Kayak", group: "Fitness & Açık Hava" },
  { id: "snowboarding", label: "Snowboard", group: "Fitness & Açık Hava" },
  { id: "surfing", label: "Sörf", group: "Fitness & Açık Hava" },
  { id: "kayaking", label: "Kano / Kayak", group: "Fitness & Açık Hava" },
  { id: "scuba_diving", label: "Dalış", group: "Fitness & Açık Hava" },
  { id: "self_improvement", label: "Yoga / Meditasyon", group: "Fitness & Açık Hava" },

  // Sosyal & Buluşma
  { id: "favorite", label: "Date / Buluşma", group: "Sosyal & Buluşma" },
  { id: "groups", label: "Grup Etkinliği", group: "Sosyal & Buluşma" },
  { id: "diversity_3", label: "Topluluk", group: "Sosyal & Buluşma" },
  { id: "celebration", label: "Kutlama", group: "Sosyal & Buluşma" },
  { id: "cake", label: "Doğum Günü", group: "Sosyal & Buluşma" },
  { id: "local_florist", label: "Romantik", group: "Sosyal & Buluşma" },
  { id: "volunteer_activism", label: "Gönüllülük", group: "Sosyal & Buluşma" },
  { id: "wc", label: "Networking", group: "Sosyal & Buluşma" },

  // Yeme-İçme
  { id: "local_cafe", label: "Kahve", group: "Yeme-İçme" },
  { id: "restaurant", label: "Restoran", group: "Yeme-İçme" },
  { id: "local_bar", label: "Bar", group: "Yeme-İçme" },
  { id: "nightlife", label: "Gece Hayatı", group: "Yeme-İçme" },
  { id: "wine_bar", label: "Şarap", group: "Yeme-İçme" },
  { id: "bakery_dining", label: "Fırın / Tatlı", group: "Yeme-İçme" },
  { id: "ramen_dining", label: "Yemek Atölyesi", group: "Yeme-İçme" },
  { id: "icecream", label: "Dondurma", group: "Yeme-İçme" },
  { id: "brunch_dining", label: "Brunch", group: "Yeme-İçme" },

  // Eğlence & Kültür
  { id: "movie", label: "Sinema", group: "Eğlence & Kültür" },
  { id: "theater_comedy", label: "Tiyatro", group: "Eğlence & Kültür" },
  { id: "music_note", label: "Müzik", group: "Eğlence & Kültür" },
  { id: "festival", label: "Festival", group: "Eğlence & Kültür" },
  { id: "museum", label: "Müze", group: "Eğlence & Kültür" },
  { id: "palette", label: "Sanat", group: "Eğlence & Kültür" },
  { id: "camera_alt", label: "Fotoğraf", group: "Eğlence & Kültür" },
  { id: "photo_camera", label: "Fotoğrafçılık", group: "Eğlence & Kültür" },
  { id: "mic", label: "Stand-up / Konuşma", group: "Eğlence & Kültür" },
  { id: "queue_music", label: "Konser", group: "Eğlence & Kültür" },
  { id: "piano", label: "Enstrüman", group: "Eğlence & Kültür" },
  { id: "auto_awesome", label: "Parti", group: "Eğlence & Kültür" },

  // Doğa & Gezi
  { id: "park", label: "Park", group: "Doğa & Gezi" },
  { id: "forest", label: "Orman", group: "Doğa & Gezi" },
  { id: "terrain", label: "Doğa", group: "Doğa & Gezi" },
  { id: "landscape", label: "Manzara", group: "Doğa & Gezi" },
  { id: "beach_access", label: "Plaj", group: "Doğa & Gezi" },
  { id: "pets", label: "Hayvan Dostu", group: "Doğa & Gezi" },
  { id: "travel_explore", label: "Keşif", group: "Doğa & Gezi" },
  { id: "flight", label: "Seyahat", group: "Doğa & Gezi" },
  { id: "train", label: "Tren Gezisi", group: "Doğa & Gezi" },
  { id: "directions_car", label: "Road Trip", group: "Doğa & Gezi" },
  { id: "sailing", label: "Yelken", group: "Doğa & Gezi" },
  { id: "anchor", label: "Tekne", group: "Doğa & Gezi" },

  // Eğitim & İş
  { id: "school", label: "Eğitim", group: "Eğitim & İş" },
  { id: "menu_book", label: "Kitap Kulübü", group: "Eğitim & İş" },
  { id: "science", label: "Bilim", group: "Eğitim & İş" },
  { id: "psychology", label: "Psikoloji", group: "Eğitim & İş" },
  { id: "lightbulb", label: "Atölye", group: "Eğitim & İş" },
  { id: "work", label: "Kariyer", group: "Eğitim & İş" },
  { id: "business_center", label: "İş Buluşması", group: "Eğitim & İş" },

  // Alışveriş
  { id: "shopping_bag", label: "Alışveriş", group: "Alışveriş" },
  { id: "store", label: "Mağaza", group: "Alışveriş" },
  { id: "storefront", label: "Pazar", group: "Alışveriş" },
  { id: "local_mall", label: "AVM", group: "Alışveriş" },

  // Sağlık & Wellness
  { id: "health_and_safety", label: "Sağlık", group: "Sağlık & Wellness" },
  { id: "spa", label: "Spa", group: "Sağlık & Wellness" },
  { id: "medical_services", label: "Sağlık Hizmeti", group: "Sağlık & Wellness" },
  { id: "healing", label: "Wellness", group: "Sağlık & Wellness" },

  // Genel
  { id: "event", label: "Genel Etkinlik", group: "Genel" },
  { id: "stars", label: "Öne Çıkan", group: "Genel" }
];

export function categoryIconLabel(iconName: string) {
  return categoryIconOptions.find((icon) => icon.id === iconName)?.label ?? iconName;
}

export function groupCategoryIcons(filter = "") {
  const query = filter.trim().toLowerCase();
  const filtered = query
    ? categoryIconOptions.filter(
        (icon) =>
          icon.id.includes(query) ||
          icon.label.toLowerCase().includes(query) ||
          icon.group.toLowerCase().includes(query)
      )
    : categoryIconOptions;

  return categoryIconGroups
    .map((group) => ({
      group,
      icons: filtered.filter((icon) => icon.group === group)
    }))
    .filter((section) => section.icons.length > 0);
}
