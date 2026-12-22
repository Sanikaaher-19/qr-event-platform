import { apiRequest } from "./api.js";


// ============================================================
// CREATE PAYMENT ORDER
// ============================================================

export const createPaymentOrder = async ({
    registrationId,
    eventId,
    attendeeId,
    idempotencyKey,
}) => {

    try {

        const response =
            await apiRequest(
                "/payments/create-order",
                {
                    method: "POST",

                    headers: {
                        "Idempotency-Key": idempotencyKey,
                    },

                    body: {

                        registrationId,

                        eventId,

                        attendeeId,

                    },
                }
            );


        return response;

    } catch (error) {

        console.error(
            "Create Payment Order Error:",
            error
        );

        throw error;

    }

};


// ============================================================
// VERIFY PAYMENT
// ============================================================

export const verifyPayment = async ({
    razorpayOrderId,
    razorpayPaymentId,
    razorpaySignature,
    registrationId,
}) => {

    try {

        const response =
            await apiRequest(
                "/payments/verify",
                {
                    method: "POST",

                    body: {

                        razorpayOrderId,

                        razorpayPaymentId,

                        razorpaySignature,

                        registrationId,

                    },
                }
            );


        return response;

    } catch (error) {

        console.error(
            "Verify Payment Error:",
            error
        );

        throw error;

    }

};