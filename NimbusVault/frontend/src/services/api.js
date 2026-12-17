
const API_BASE_URL = 'http://localhost:8080/api/v1';

// Reusable authenticated API request
export async function apiRequest(endpoint, options = {}) {
    const accessToken = sessionStorage.getItem('accessToken');

    if (!accessToken) {
        throw new Error('Your session has expired. Please log in again.');
    }

    const headers = {
        ...options.headers,
        Authorization: `Bearer ${accessToken}`
    };

    const response = await fetch(`${API_BASE_URL}${endpoint}`, {
        ...options,
        headers
    });

    if (response.status === 401) {
        sessionStorage.clear();
        window.location.href = '/login';
        throw new Error('Session expired. Please log in again.');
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
