'use strict';

const {randomUUID} = require('node:crypto');
const {LostSpamClient} = require('./index');

async function main() {
    const client = new LostSpamClient();
    await client.activateClient({
        activation_key: 'YOUR_ACTIVATION_KEY',
        client_type: 'custom',
        client_name: 'Node.js SDK example',
        device_id: 'YOUR_STABLE_INSTALLATION_ID',
        domain: 'example.com'
    });
    const result = await client.checkForm({
        request_id: randomUUID(),
        domain: 'example.com',
        form_id: 'contact',
        fields: {email: 'john@example.com', message: 'Hello from the Node.js SDK example.'},
        sender_email: 'john@example.com',
        message: 'Hello from the Node.js SDK example.',
        source: 'node-sdk-example'
    });
    console.log(JSON.stringify(result, null, 2));
}

main().catch((error) => {
    console.error(error instanceof Error ? error.message : error);
    process.exitCode = 1;
});
