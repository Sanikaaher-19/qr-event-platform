const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080/api";
const BACKEND_URL = API_URL.replace(/\/api(?:\/v\d+)?\/?$/i, "").replace(/\/$/, "");

export const resolveEventImageUrl = (event) => {
	const image =
		event?.imageUrl ||
		event?.posterUrl ||
		event?.bannerUrl ||
		event?.coverImageUrl ||
		event?.thumbnailUrl ||
		"";

	if (!image || /^(https?:|data:|blob:)/i.test(image)) {
		return image;
	}

	return new URL(image, `${BACKEND_URL}/`).toString();
};
