
const API_BASE_URL = 'http://localhost:8080/api/v1';

// Prevent multiple API requests from refreshing at the same time.
let refreshPromise = null;

// Refresh the access token.
async function refreshAccessToken() {
    if (refreshPromise) {
        return refreshPromise;
    }

    refreshPromise = (async () => {
        const refreshToken = sessionStorage.getItem('refreshToken');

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

        // Store both newly generated tokens.
        sessionStorage.setItem('accessToken', data.accessToken);
        sessionStorage.setItem('refreshToken', data.refreshToken);

        return data.accessToken;
    })();

    try {
        return await refreshPromise;
    } finally {
        refreshPromise = null;
    }
}

// Reusable authenticated API request.
export async function apiRequest(endpoint, options = {}) {
    let accessToken = sessionStorage.getItem('accessToken');

    if (!accessToken) {
        throw new Error('Your session has expired. Please log in again.');
    }

    const makeRequest = (token) => {
        const headers = {
            ...options.headers,
            Authorization: `Bearer ${token}`
        };

        return fetch(`${API_BASE_URL}${endpoint}`, {
            ...options,
            headers
        });
    };

    // First API request.
    let response = await makeRequest(accessToken);

    // If access token expires, refresh automatically.
    if (response.status === 401) {
        try {
            accessToken = await refreshAccessToken();

            // Retry the original API request with the new token.
            response = await makeRequest(accessToken);

        } catch (error) {
            sessionStorage.clear();
            window.location.href = '/login';

            throw new Error('Session expired. Please log in again.');
        }
    }

    if (!response.ok) {
        const errorText = await response.text();

        let errorMessage = 'Something went wrong.';

        try {
            const errorData = JSON.parse(errorText);
            errorMessage = errorData.message || errorMessage;
        } catch {
            if (errorText) {
                errorMessage = errorText;
            }
        }

        throw new Error(errorMessage);
    }

    if (response.status === 204) {
        return null;
    }

    const contentType = response.headers.get('content-type');

    if (contentType?.includes('application/json')) {
        return response.json();
    }

    return response;
}

export default apiRequest;
