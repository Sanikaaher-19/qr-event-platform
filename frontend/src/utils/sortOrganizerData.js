const timestamp = (value) => {
    if (!value) return 0;
    const parsed = new Date(value).getTime();
    return Number.isNaN(parsed) ? 0 : parsed;
};

export const isCancelledEvent = (event) =>
    /cancelled|canceled/i.test(String(event.status || ""));

export const getEventStartTime = (event) => {
    if (!event.date) return 0;
    const parsed = new Date(`${event.date}T${event.time || "00:00"}`).getTime();
    return Number.isNaN(parsed) ? 0 : parsed;
};

export const isUpcomingEvent = (event) =>
    Boolean(event.date) && getEventStartTime(event) >= Date.now();

export const sortOrganizerEvents = (events) => {
    const now = Date.now();

    return [...events].sort((first, second) => {
        const firstCancelled = isCancelledEvent(first);
        const secondCancelled = isCancelledEvent(second);
        if (firstCancelled !== secondCancelled) return firstCancelled ? 1 : -1;

        if (firstCancelled) {
            return timestamp(second.createdAt) - timestamp(first.createdAt);
        }

        const firstStart = getEventStartTime(first);
        const secondStart = getEventStartTime(second);
        const firstUpcoming = firstStart >= now;
        const secondUpcoming = secondStart >= now;

        if (firstUpcoming !== secondUpcoming) return firstUpcoming ? -1 : 1;
        if (firstUpcoming) return firstStart - secondStart;

        return timestamp(second.createdAt) - timestamp(first.createdAt);
    });
};

export const sortRecentAttendees = (attendees) =>
    [...attendees].sort((first, second) => {
        const firstConfirmed = String(first.status || "").toUpperCase() === "CONFIRMED";
        const secondConfirmed = String(second.status || "").toUpperCase() === "CONFIRMED";
        if (firstConfirmed !== secondConfirmed) return firstConfirmed ? -1 : 1;
        return timestamp(second.registeredAt) - timestamp(first.registeredAt);
    });

export const sortRecentTickets = (tickets) =>
    [...tickets].sort((first, second) => timestamp(second.issuedAt) - timestamp(first.issuedAt));