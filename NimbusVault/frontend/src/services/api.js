
const API_BASE_URL = 'http://localhost:8080/api/v1';

// Prevent multiple simultaneous token refresh requests.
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
                body: JSON.stringify({ refreshToken })
            }
        );

        if (!response.ok) {
            throw new Error('Refresh token expired or invalid.');
        }

        const data = await response.json();

        if (!data.accessToken || !data.refreshToken) {
            throw new Error('Invalid refresh response.');
        }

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

// Clear authentication data.
function clearAuthentication() {
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');
}

// Logout the current user.
export function logout() {
    clearAuthentication();

    // Redirect to login page.
    window.location.replace('/login');
}

// Redirect to login while preserving the current URL.
function redirectToLogin() {
    const currentPath =
        window.location.pathname +
        window.location.search +
        window.location.hash;

    const loginUrl = `/login?returnUrl=${encodeURIComponent(currentPath)}`;

    window.location.replace(loginUrl);
}

// Common API request.
export async function apiRequest(endpoint, options = {}) {
    let accessToken = localStorage.getItem('accessToken');

    if (!accessToken) {
        throw new Error('Your session has expired. Please log in again.');
    }

    const makeRequest = (token) => {
        const headers = new Headers(options.headers || {});

        headers.set('Authorization', `Bearer ${token}`);

        return fetch(`${API_BASE_URL}${endpoint}`, {
            ...options,
            headers
        });
    };

    // First request.
    let response = await makeRequest(accessToken);

    // Refresh token if access token has expired.
    if (response.status === 401) {
        try {
            accessToken = await refreshAccessToken();

            // Retry original request.
            response = await makeRequest(accessToken);

            // Clear authentication if retry also fails.
            if (response.status === 401) {
                throw new Error('Authentication failed after token refresh.');
            }
        } catch (error) {
            clearAuthentication();
            redirectToLogin();

            throw new Error('Session expired. Please log in again.');
        }
    }

    // Handle API errors.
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

    // No content response.
    if (response.status === 204) {
        return null;
    }

    // Return JSON responses as JavaScript objects.
    const contentType = response.headers.get('content-type');

    if (contentType?.includes('application/json')) {
        return response.json();
    }

    // Return file responses as raw Response objects.
    return response;
}

export default apiRequest;
