export type Category = "SERIE" | "FILME" | "ANIME" | "DORAMA";
export type MediaType = "TV" | "MOVIE";
export type LibraryStatus = "WATCHING" | "WANT_TO_WATCH" | "COMPLETED" | "PAUSED" | "DROPPED";

export const STATUS_LABELS: Record<LibraryStatus, string> = {
  WATCHING: "Assistindo",
  WANT_TO_WATCH: "Quero assistir",
  COMPLETED: "Concluído",
  PAUSED: "Assistindo",
  DROPPED: "Assistindo",
};
export const STATUS_OPTIONS: [LibraryStatus, string][] = [
  ["WATCHING", "Assistindo"],
  ["WANT_TO_WATCH", "Quero assistir"],
  ["COMPLETED", "Concluído"],
];
export const CATEGORY_LABELS: Record<Category, string> = {
  SERIE: "Série", FILME: "Filme", ANIME: "Anime", DORAMA: "Dorama",
};
export function categoryLabel(category: Category, mediaType?: MediaType): string {
  if (category === "ANIME" && mediaType === "MOVIE") return "Filme · Anime";
  return CATEGORY_LABELS[category] || category;
}

export interface User { id: number; name: string; email: string }
export interface AuthResponse { token: string; user: User }

export interface CatalogItem {
  tmdbId: number; mediaType: MediaType; category: Category; name: string;
  originalName: string | null; posterUrl: string | null; backdropUrl: string | null;
  overview: string | null; year: number | null; voteAverage: number | null; genres: string[];
}
export interface Provider { name: string; logoUrl: string | null }
export interface Providers {
  link: string | null; flatrate: Provider[]; rent: Provider[];
  buy: Provider[]; free: Provider[]; ads: Provider[];
}
export interface SeasonSummary {
  seasonNumber: number; name: string; episodeCount: number;
  airDate: string | null; posterUrl: string | null; watchedCount: number;
}
export interface LibraryEntry {
  id: number; tmdbId: number; mediaType: MediaType; category: Category; name: string;
  posterUrl: string | null; year: number | null; status: LibraryStatus;
  rating: number | null; watchedEpisodes: number; totalEpisodes: number;
  addedAt: string; updatedAt: string; favorite?: boolean;
  voteAverage?: number | null; runtimeMinutes?: number | null;
}
export interface TitleDetail extends CatalogItem {
  status: string | null; numberOfSeasons: number | null; numberOfEpisodes: number | null;
  runtimeMinutes: number | null; seasons: SeasonSummary[];
  nextEpisode: { seasonNumber: number; episodeNumber: number; name: string; airDate: string | null } | null;
  providers: Providers | null; cast?: { name: string; character: string | null; photoUrl: string | null }[];
  trailerUrl?: string | null; similar?: CatalogItem[];
  collection?: { name: string | null; items: CatalogItem[] } | null;
  library: LibraryEntry | null;
}
export interface Episode {
  episodeNumber: number; name: string; overview: string | null;
  airDate: string | null; runtimeMinutes: number | null; stillUrl: string | null; watched: boolean;
}
export interface SeasonDetail { seasonNumber: number; name: string; episodes: Episode[] }

export interface ContinueWatching {
  libraryEntryId: number; tmdbId: number; mediaType: MediaType; category: Category;
  name: string; posterUrl: string | null; nextSeason: number; nextEpisode: number;
  watchedEpisodes: number; totalEpisodes: number; progressPercent: number;
}
export interface UpcomingItem {
  libraryEntryId: number; tmdbId: number; mediaType: MediaType; category: Category;
  name: string; posterUrl: string | null; seasonNumber: number | null;
  episodeNumber: number | null; episodeName: string | null;
  brazilReleaseDate: string | null; confirmedInBrazil: boolean;
  platformName: string | null; platformLogoUrl: string | null;
}
export interface Stats {
  watchedEpisodes: number; watchedMovies: number; totalMinutes: number;
  titlesInLibrary: number; completedTitles: number;
  byStatus: Partial<Record<LibraryStatus, number>>;
}
export const mediaPath = (m: MediaType) => (m === "MOVIE" ? "movie" : "tv");
export const titleHref = (m: MediaType, id: number) => `/titulo/${mediaPath(m)}/${id}`;

export interface AppNotification { id: number; tmdbId: number | null; mediaType: MediaType | null; message: string; read: boolean; createdAt: string; releaseDate?: string | null }
export interface CalendarItem { tmdbId: number; mediaType: MediaType; category: Category; name: string; posterUrl: string | null; seasonNumber: number | null; episodeNumber: number | null; episodeName: string | null; date: string; platformName: string | null }
export interface HistoryItem { tmdbId: number; mediaType: MediaType; category: Category; name: string; posterUrl: string | null; seasonNumber: number | null; episodeNumber: number | null; watchedAt: string; episodeCount?: number }
export interface CustomList { id: number; name: string; items: LibraryEntry[] }
