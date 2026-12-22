import api from "./api";

export const registerOrganizer = async (data) => {
    const response = await api.post(
        "/auth/register/organizer",
        data
    );

    return response.data;
};

export const registerAttendee = async (data) => {
    const response = await api.post(
        "/auth/register/attendee",
        data
    );

    return response.data;
};

export const login = async (data) => {
    const response = await api.post(
        "/auth/login",
        data
    );

    return response.data;
};