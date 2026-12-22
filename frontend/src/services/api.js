import axios from "axios";

const api = axios.create({
    baseURL:
        import.meta.env.VITE_API_URL ||
        "https://main-qr-event-platform-sanikas-workspace.light-cloud.io/api",

    timeout: 15000,

    headers: {
        "Content-Type": "application/json",
    },
});


/*
|--------------------------------------------------------------------------
| API REQUEST HELPER
|--------------------------------------------------------------------------
|
| All frontend API requests go through this function.
|
| JSON request:
|   body -> normal JavaScript object
|
| File upload:
|   body -> FormData
|
| For FormData we MUST NOT manually set
| Content-Type: application/json.
|
| Browser will automatically set:
| multipart/form-data; boundary=...
|
|--------------------------------------------------------------------------
*/

export const apiRequest = async (path, options = {}) => {

    console.log("🌐 API REQUEST:", {
        method: options.method || "GET",
        url: path,
        body: options.body,
    });

    try {

        const response = await api.request({

            url: path,

            method: options.method || "GET",

            data: options.body,

            headers: options.headers,

            responseType: options.responseType,
        });


        console.log(
            "✅ API RESPONSE:",
            path,
            response.status,
            response.data
        );


        return unwrapApiResponse(response);

    } catch (error) {

        console.error("❌ API ERROR:", path);

        console.error(
            "Status:",
            error.response?.status
        );

        console.error(
            "Response:",
            error.response?.data
        );

        console.error(
            "Message:",
            error.message
        );

        throw error;
    }
};


/*
|--------------------------------------------------------------------------
| REQUEST INTERCEPTOR
|--------------------------------------------------------------------------
|
| Automatically attaches JWT token.
|
| Also handles FormData.
|
|--------------------------------------------------------------------------
*/

api.interceptors.request.use(

    (config) => {

        const token = localStorage.getItem("token");


        /*
        |--------------------------------------------------------------------------
        | JWT
        |--------------------------------------------------------------------------
        */

        if (token) {

            config.headers.Authorization =
                `Bearer ${token}`;
        }


        /*
        |--------------------------------------------------------------------------
        | IMPORTANT: FORM DATA
        |--------------------------------------------------------------------------
        |
        | If request body is FormData,
        | remove JSON Content-Type.
        |
        | Browser will automatically create:
        |
        | multipart/form-data; boundary=...
        |
        |--------------------------------------------------------------------------
        */

        if (
            config.data instanceof FormData &&
            config.headers
        ) {

            delete config.headers["Content-Type"];
        }


        return config;
    },

    (error) =>
        Promise.reject(error)
);


/*
|--------------------------------------------------------------------------
| RESPONSE INTERCEPTOR
|--------------------------------------------------------------------------
*/

api.interceptors.response.use(

    (response) => {

        /*
        |--------------------------------------------------------------------------
        | Blob response
        |--------------------------------------------------------------------------
        |
        | Used for PDF downloads etc.
        |
        |--------------------------------------------------------------------------
        */

        if (
            response.config?.responseType === "blob"
        ) {

            return response;
        }


        /*
        |--------------------------------------------------------------------------
        | API wrapper response
        |--------------------------------------------------------------------------
        */

        response.data =
            unwrapApiResponse(response);


        return response;
    },


    (error) => {

        /*
        |--------------------------------------------------------------------------
        | Unauthorized
        |--------------------------------------------------------------------------
        */

        if (
            error.response?.status === 401
        ) {

            localStorage.removeItem("token");

            localStorage.removeItem("user");

            window.location.href = "/login";
        }


        return Promise.reject(error);
    }
);


/*
|--------------------------------------------------------------------------
| UNWRAP API RESPONSE
|--------------------------------------------------------------------------
|
| If backend returns:
|
| {
|    data: {...},
|    error: null
| }
|
| return only data.
|
|--------------------------------------------------------------------------
*/

const unwrapApiResponse = (response) => {

    /*
    |--------------------------------------------------------------------------
    | Blob
    |--------------------------------------------------------------------------
    */

    if (
        response.config?.responseType === "blob"
    ) {

        return response.data;
    }


    const body = response.data;


    /*
    |--------------------------------------------------------------------------
    | Wrapped response
    |--------------------------------------------------------------------------
    */

    if (
        body &&
        Object.prototype.hasOwnProperty.call(
            body,
            "data"
        ) &&
        Object.prototype.hasOwnProperty.call(
            body,
            "error"
        )
    ) {

        return body.data;
    }


    /*
    |--------------------------------------------------------------------------
    | Normal response
    |--------------------------------------------------------------------------
    */

    return body;
};


export default api;