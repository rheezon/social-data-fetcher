Markdown

# Facebook Comment Fetcher Service: Setup Guide

Thank you for purchasing this service. This guide will help you set up the service to run 24/7 on your server or computer.

## Prerequisites

1.  **A Server/Computer:** This service must run on a computer that is **always on**.
2.  **Docker:** You must install Docker on your machine. You can download it from [docker.com](https://www.docker.com/products/docker-desktop/). This is a one-time setup.

## Step 1: Add Your Secret Keys

You must provide your own secret keys for the service to work. Place these files in the same folder as this `README.md`:

1.  **`application.yml`:** Create this file by copying `src/main/resources/application.example.yml` to the root folder and renaming it. Edit it and fill in your Facebook Page `page-id`, `access-token`, and your Google Sheet `sheetId` and `sheet-range`.
2.  **`service-account-key.json`:** Place your Google service account key file (downloaded from your Google Cloud project) in this folder. See the `service-account-key.example.json` file for the expected structure.
3.  **`fb_comments_timestamp.json`:** Create a new, **empty file** with this exact name in this folder. This file is the service's "memory" and is required to prevent duplicate comments.

## Step 2: Build the Service (Run This Command Once)

Open a terminal or command prompt in this folder. Run the following command to build the service "box."

```bash
docker build -t fb-fetcher .
Step 3: Run the Service (Run This Command Once)
This is the final command. It will start your service, and it will automatically restart if your computer reboots or if the application crashes.

Copy and paste this entire command into your terminal:

Bash

docker run \
    --name facebook-service \
    --restart always \
    -v "$(pwd)/application.yml:/app/application.yml" \
    -v "$(pwd)/service-account-key.json:/app/service-account-key.json" \
    -v "$(pwd)/fb_comments_timestamp.json:/app/fb_comments_timestamp.json" \
    -d fb-fetcher
--name facebook-service: Gives the service a permanent name.

--restart always: This is the key. It automatically restarts on reboot or crash.

-d: Runs the service in "detached" mode (in the background).

That's it! Your service is now running.
