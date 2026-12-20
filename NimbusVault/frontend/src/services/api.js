
const API_BASE_URL = 'http://localhost:8080/api/v1';

// Prevent multiple API requests from refreshing at the same time.
let refreshPromise = null;

// Refresh the access token.
async function refreshAccessToken() {

    if (refreshPromise) {
        return refreshPromise;
    }

    refreshPromise = (async () => {

        const refreshToken = localStorage.getItem('refreshToken');

        if (!refreshToken) {
            throw new Error('Refresh token not found.');
        }

        const response = await fetch(
            `${API_BASE_URL}/auth/refresh-token`,
            {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    refreshToken: refreshToken
                })
            }
        );

        if (!response.ok) {
            throw new Error('Refresh token expired or invalid.');
        }

        const data = await response.json();

        if (!data.accessToken || !data.refreshToken) {
            throw new Error('Invalid refresh response.');
        }

        // SAVE NEW TOKENS
        localStorage.setItem('accessToken', data.accessToken);
        localStorage.setItem('refreshToken', data.refreshToken);

        return data.accessToken;

    })();

    try {

        return await refreshPromise;

    } finally {

        refreshPromise = null;

    }

}

// CLEAR AUTHENTICATION DATA
function clearAuthentication() {

    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');

}

// COMMON API REQUEST
export async function apiRequest(endpoint, options = {}) {

    let accessToken = localStorage.getItem('accessToken');

    if (!accessToken) {
        throw new Error('Your session has expired. Please log in again.');
    }

    // CREATE API REQUEST
    const makeRequest = (token) => {

        const headers = new Headers(options.headers || {});

        headers.set('Authorization', `Bearer ${token}`);

        return fetch(
            `${API_BASE_URL}${endpoint}`,
            {
                ...options,
                headers
            }
        );

    };

    // FIRST API REQUEST
    let response = await makeRequest(accessToken);

    // ACCESS TOKEN EXPIRED
    if (response.status === 401) {

        try {

            // REFRESH ACCESS TOKEN
            accessToken = await refreshAccessToken();

            // RETRY ORIGINAL API REQUEST
            response = await makeRequest(accessToken);

        } catch (error) {

            // REFRESH FAILED
            clearAuthentication();

            window.location.href = '/login';

            throw new Error(
                'Session expired. Please log in again.'
            );

        }

    }

    // HANDLE API ERRORS
    if (!response.ok) {

        const errorText = await response.text();

        let errorMessage = 'Something went wrong.';

        try {

            const errorData = JSON.parse(errorText);

            errorMessage =
                errorData.message ||
                errorData.error ||
                errorData.detail ||
                errorMessage;

        } catch {

            if (errorText) {
                errorMessage = errorText;
            }

        }

        throw new Error(errorMessage);

    }

    // NO CONTENT RESPONSE
    if (response.status === 204) {
        return null;
    }

    // JSON RESPONSE
    const contentType = response.headers.get('content-type');

    if (contentType?.includes('application/json')) {
        return response.json();
    }

    // RETURN FILE OR OTHER RESPONSE
    return response;

}

export default apiRequest;
