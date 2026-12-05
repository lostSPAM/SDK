'use strict';

const {randomUUID} = require('node:crypto');
const {lostspam} = require('./lostspam');

async function main() {
    // Replace both placeholders inside lostspam.js first.
    const result = await lostspam({
        request_id: randomUUID(),
        domain: 'example.com',
        form_id: 'contact',
        fields: {email: 'john@example.com', message: 'Hello from the Node.js simple example.'},
        sender_email: 'john@example.com',
        message: 'Hello from the Node.js simple example.',
        source: 'node-simple-example'
    });
    console.log(JSON.stringify(result, null, 2));
}

main().catch((error) => {
    console.error(error instanceof Error ? error.message : error);
    process.exitCode = 1;
});
