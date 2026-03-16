# epay directory

This directory is reserved for real epay gateway code and related deployment files.

No local mock gateway is kept in this project.

Use your actual gateway endpoint in system config:

- `epay_api`: reachable gateway base URL
- `epay_pid`: merchant id
- `epay_key`: merchant secret/sign key

You can place gateway implementation here (`backend/java/epay`) or deploy it separately.
As long as `epay_api` is reachable from backend, recharge flow can work.
