
const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

let refreshPromise = null;

// Get authentication tokens from the current tab
const getAccessToken = () => sessionStorage.getItem('accessToken');
const getRefreshToken = () => sessionStorage.getItem('refreshToken');

// Save authentication tokens in the current tab
const saveTokens = (accessToken, refreshToken) => {
    if (accessToken) {
        sessionStorage.setItem('accessToken', accessToken);
    }

    if (refreshToken) {
        sessionStorage.setItem('refreshToken', refreshToken);
    }
};

// Clear only the current tab's authentication data
const clearAuthentication = () => {
    sessionStorage.removeItem('accessToken');
    sessionStorage.removeItem('refreshToken');
    sessionStorage.removeItem('user');
};

// Redirect to login
const redirectToLogin = () => {
    clearAuthentication();

    if (window.location.pathname !== '/login') {
        window.location.href = '/login';
    }
};

// Refresh access token
const refreshAccessToken = async () => {
    const refreshToken = getRefreshToken();

    if (!refreshToken) {
        throw new Error('Refresh token is missing.');
    }

    const response = await fetch(
        `${API_BASE_URL}/auth/refresh-token`,
        {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({ refreshToken }),
        }
    );

    if (!response.ok) {
        throw new Error('Unable to refresh authentication token.');
    }

    const data = await response.json();

    if (!data.accessToken) {
        throw new Error('Access token was not returned.');
    }

    saveTokens(data.accessToken, data.refreshToken || refreshToken);

    return data.accessToken;
};

// Main API request function
const apiRequest = async (endpoint, options = {}) => {
    const {
        headers: customHeaders = {},
        responseType,
        ...requestOptions
    } = options;

    const makeRequest = async (token) => {
        const headers = { ...customHeaders };

        if (token) {
            headers.Authorization = `Bearer ${token}`;
        }

        const isFormData = requestOptions.body instanceof FormData;

        if (
            !isFormData &&
            requestOptions.body !== undefined &&
            !headers['Content-Type']
        ) {
            headers['Content-Type'] = 'application/json';
        }

        return fetch(`${API_BASE_URL}${endpoint}`, {
            ...requestOptions,
            headers,
        });
    };

    let accessToken = getAccessToken();

    if (!accessToken) {
        redirectToLogin();
        throw new Error('Your session has expired. Please log in again.');
    }

    let response = await makeRequest(accessToken);

    // Refresh access token once after an unauthorized response
    if (response.status === 401 && endpoint !== '/auth/refresh-token') {
        try {
            if (!refreshPromise) {
                refreshPromise = refreshAccessToken().finally(() => {
                    refreshPromise = null;
                });
            }

            accessToken = await refreshPromise;
            response = await makeRequest(accessToken);
        } catch (error) {
            redirectToLogin();
            throw new Error('Your session has expired. Please log in again.');
        }
    }

    if (response.status === 401) {
        redirectToLogin();
        throw new Error('Your session has expired. Please log in again.');
    }

    if (!response.ok) {
        let errorMessage = `Request failed with status ${response.status}`;

        try {
            const errorData = await response.json();
            errorMessage =
                errorData.message ||
                errorData.error ||
                errorMessage;
        } catch {
            // Keep the default error message
        }

        throw new Error(errorMessage);
    }

    if (response.status === 204) {
        return null;
    }

    if (responseType === 'blob') {
        return response.blob();
    }

    const contentType = response.headers.get('content-type');

    if (contentType && contentType.includes('application/json')) {
        return response.json();
    }

    return response;
};

// Logout only from the current tab
export const logout = async () => {
    const accessToken = getAccessToken();
    const refreshToken = getRefreshToken();

    try {
        if (accessToken && refreshToken) {
            await fetch(`${API_BASE_URL}/auth/logout`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    Authorization: `Bearer ${accessToken}`,
                },
                body: JSON.stringify({ refreshToken }),
            });
        }
    } catch (error) {
        console.error('Backend logout request failed:', error);
    } finally {
        // Always clear only this tab's authentication data
        clearAuthentication();
        window.location.href = '/login';
    }
};

export default apiRequest;
