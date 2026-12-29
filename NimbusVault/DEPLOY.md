# Deploy NimbusVault

You need: an Ubuntu server (4 GB RAM or more) and a domain whose A record points to the server IP.
Open ports 22, 80 and 443.

## First deploy (on the server)

    curl -fsSL https://get.docker.com | sudo sh
    sudo usermod -aG docker $USER      # then log out and back in
    git clone https://github.com/dev-mathan/Java-Projects.git ~/Java-Projects
    cd ~/Java-Projects/NimbusVault
    cp prod.env.example .env
    nano .env                          # fill in every value
    docker compose -f docker-compose.prod.yml up -d --build

Check: `docker compose -f docker-compose.prod.yml logs -f app`, then open https://your-domain

## First admin

Register in the app, then run (change the email):

    docker compose -f docker-compose.prod.yml exec postgres \
      sh -c 'psql -U "$POSTGRES_USER" -d nimbusvault -c "UPDATE users SET role='"'"'ADMIN'"'"' WHERE email='"'"'you@example.com'"'"';"'

## Notes

- Google sign-in: add https://your-domain to "Authorized JavaScript origins" in Google Cloud Console.
- Mail: Gmail needs an App Password.
- Mobile OTP is only written to the app logs. No real SMS is sent.
- Back up the database and the `miniodata` volume.
