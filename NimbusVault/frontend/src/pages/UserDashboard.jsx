
import { useEffect, useState } from 'react';
import apiRequest from '../services/api';

function UserDashboard() {

    const [storage, setStorage] = useState(null);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {

        async function fetchStorageUsage() {

            try {

                setIsLoading(true);
                setError('');

                const data = await apiRequest('/files/storage');

                setStorage(data);

            } catch (error) {

                setError(error.message);

            } finally {

                setIsLoading(false);

            }
        }

        fetchStorageUsage();

    }, []);

    function formatStorage(bytes) {

        if (bytes === null || bytes === undefined) {
            return '0 Bytes';
        }

        if (bytes === 0) {
            return '0 Bytes';
        }

        const units = ['Bytes', 'KB', 'MB', 'GB', 'TB'];

        const index = Math.floor(
            Math.log(bytes) / Math.log(1024)
        );

        return `${(bytes / Math.pow(1024, index)).toFixed(2)} ${units[index]}`;
    }

    return (

        <div>

            <h1>Welcome to NimbusVault</h1>

            <h2>User Dashboard</h2>

            <section>

                <h3>Storage Usage</h3>

                {isLoading && <p>Loading storage information...</p>}

                {error && <p role="alert">{error}</p>}

                {storage && (

                    <div>

                        <p>
                            Used: {formatStorage(storage.storageUsed)}
                        </p>

                        <p>
                            Total: {formatStorage(storage.storageLimit)}
                        </p>

                        <p>
                            Remaining: {formatStorage(storage.remainingStorage)}
                        </p>

                        <p>
                            Usage: {storage.usagePercentage}%
                        </p>

                        <progress
                            value={Number(storage.usagePercentage)}
                            max="100"
                        />

                    </div>

                )}

            </section>

        </div>

    );
}

export default UserDashboard;
