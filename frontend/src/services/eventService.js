import { apiRequest } from "./api.js";


export const eventService = {

    /*
    |--------------------------------------------------------------------------
    | PUBLIC EVENTS
    |--------------------------------------------------------------------------
    */

    listPublic: () =>
        apiRequest("/events/public"),


    /*
    |--------------------------------------------------------------------------
    | ORGANIZER EVENTS
    |--------------------------------------------------------------------------
    */

    list: () =>
        apiRequest("/events/my-events"),


    /*
    |--------------------------------------------------------------------------
    | ORGANIZER EVENT STATS
    |--------------------------------------------------------------------------
    */

    stats: () =>
        apiRequest("/events/my-events/stats"),


    /*
    |--------------------------------------------------------------------------
    | GET ORGANIZER EVENT
    |--------------------------------------------------------------------------
    */

    getOrganizerEvent: (eventId) =>
        apiRequest(`/events/${eventId}`),


    /*
    |--------------------------------------------------------------------------
    | CREATE EVENT
    |--------------------------------------------------------------------------
    |
    | Important:
    | Poster image is NOT sent here.
    |
    | First event is created.
    | Then poster is uploaded separately using uploadPoster().
    |
    |--------------------------------------------------------------------------
    */

    create: (event) =>
        apiRequest("/events", {
            method: "POST",
            body: event,
        }),


    /*
    |--------------------------------------------------------------------------
    | UPDATE EVENT
    |--------------------------------------------------------------------------
    */

    update: (eventId, event) =>
        apiRequest(`/events/${eventId}`, {
            method: "PUT",
            body: event,
        }),


    /*
    |--------------------------------------------------------------------------
    | UPLOAD EVENT POSTER
    |--------------------------------------------------------------------------
    |
    | Sends image as multipart/form-data.
    |
    | Backend endpoint:
    |
    | POST /api/events/{eventId}/poster
    |
    |--------------------------------------------------------------------------
    */

    uploadPoster: (eventId, file) => {

        const formData = new FormData();


        /*
        | Backend expects @RequestParam("file")
        */

        formData.append(
            "file",
            file
        );


        return apiRequest(
            `/events/${eventId}/poster`,
            {
                method: "POST",

                body: formData,
            }
        );
    },


    /*
    |--------------------------------------------------------------------------
    | DELETE EVENT
    |--------------------------------------------------------------------------
    */

    delete: (eventId) =>
        apiRequest(`/events/${eventId}`, {
            method: "DELETE",
        }),


    /*
    |--------------------------------------------------------------------------
    | PUBLISH EVENT
    |--------------------------------------------------------------------------
    */

    publish: (eventId) =>
        apiRequest(
            `/events/${eventId}/publish`,
            {
                method: "PATCH",
            }
        ),


    /*
    |--------------------------------------------------------------------------
    | GET PUBLIC EVENT BY SLUG
    |--------------------------------------------------------------------------
    */

    get: (slug) =>
        apiRequest(`/events/public/${slug}`),


    /*
    |--------------------------------------------------------------------------
    | ORGANIZER REGISTRATIONS
    |--------------------------------------------------------------------------
    */

    registrations: () =>
        apiRequest("/registrations/organizer"),


    /*
    |--------------------------------------------------------------------------
    | ATTENDEE REGISTRATION
    |--------------------------------------------------------------------------
    */

    register: (registration) =>
        apiRequest("/registrations", {
            method: "POST",
            body: registration,
        }),
};