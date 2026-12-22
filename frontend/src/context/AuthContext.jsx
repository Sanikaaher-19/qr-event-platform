import {
    createContext,
    useContext,
    useEffect,
    useState
} from "react";

const AuthContext = createContext();

export const AuthProvider = ({ children }) => {

    const [user, setUser] = useState(null);
    const [token, setToken] = useState(null);
    const [loading, setLoading] = useState(true);


    // =========================================================
    // LOAD SAVED LOGIN
    // =========================================================

    useEffect(() => {

        const savedToken =
            localStorage.getItem("token");

        const savedUser =
            localStorage.getItem("user");


        if (savedToken) {
            setToken(savedToken);
        }


        if (savedUser) {

            try {

                setUser(
                    JSON.parse(savedUser)
                );

            } catch (error) {

                console.error(
                    "Unable to read saved user:",
                    error
                );

                localStorage.removeItem("user");
            }
        }


        setLoading(false);

    }, []);


    // =========================================================
    // LOGIN USER
    // =========================================================

    const loginUser = (authResponse) => {

        console.log(
            "================================="
        );

        console.log(
            "LOGIN RESPONSE:",
            authResponse
        );

        console.log(
            "================================="
        );


        const receivedToken =
            authResponse?.token;


        /*
         * Backend madhun ID kontya field madhye
         * yetoy te handle karto.
         */

        const receivedId =
            authResponse?.id ||
            authResponse?._id ||
            authResponse?.userId ||
            authResponse?.attendeeId ||
            null;


        const receivedUser = {

            id: receivedId,

            name:
                authResponse?.name ||
                "",

            email:
                authResponse?.email ||
                "",

            phone:
                authResponse?.phone ||
                "",

            role:
                authResponse?.role ||
                "ATTENDEE"
        };


        console.log(
            "USER STORED IN AUTH CONTEXT:",
            receivedUser
        );


        // =====================================================
        // SAVE TOKEN
        // =====================================================

        localStorage.setItem(
            "token",
            receivedToken
        );


        // =====================================================
        // SAVE COMPLETE USER
        // =====================================================

        localStorage.setItem(
            "user",
            JSON.stringify(receivedUser)
        );


        // =====================================================
        // SAVE ATTENDEE ID SEPARATELY
        // =====================================================

        if (receivedId) {

            localStorage.setItem(
                "attendeeId",
                receivedId
            );

        } else {

            localStorage.removeItem(
                "attendeeId"
            );

        }


        // =====================================================
        // SAVE BASIC DETAILS
        // =====================================================

        localStorage.setItem(
            "userName",
            receivedUser.name
        );


        localStorage.setItem(
            "userEmail",
            receivedUser.email
        );


        // =====================================================
        // UPDATE REACT STATE
        // =====================================================

        setToken(receivedToken);

        setUser(receivedUser);
    };


    // =========================================================
    // LOGOUT
    // =========================================================

    const logout = () => {

        localStorage.removeItem(
            "token"
        );

        localStorage.removeItem(
            "user"
        );

        localStorage.removeItem(
            "attendeeId"
        );

        localStorage.removeItem(
            "userName"
        );

        localStorage.removeItem(
            "userEmail"
        );


        setToken(null);

        setUser(null);
    };


    // =========================================================
    // PROVIDER
    // =========================================================

    return (

        <AuthContext.Provider
            value={{

                user,

                token,

                loading,

                loginUser,

                logout,

                isAuthenticated:
                    !!token

            }}
        >

            {children}

        </AuthContext.Provider>

    );
};


// =============================================================
// CUSTOM HOOK
// =============================================================

export const useAuth = () => {

    return useContext(
        AuthContext
    );

};