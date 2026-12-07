// Nenko verifier (Vercel): pyta Mojanga, czy gracz wlasnie dolaczyl, i oddaje odpowiedz.
// To publiczne dane Mojanga, nic tajnego tu nie ma.
module.exports = async (req, res) => {
  const name = String(req.query.username || '');
  const serverId = String(req.query.serverId || '');
  if (!/^\w{1,16}$/.test(name) || !/^[0-9a-f]{8,64}$/.test(serverId)) {
    res.status(400).send('bad request');
    return;
  }
  const r = await fetch(
    'https://sessionserver.mojang.com/session/minecraft/hasJoined?username='
      + encodeURIComponent(name) + '&serverId=' + encodeURIComponent(serverId));
  const text = await r.text();
  res.setHeader('content-type', 'application/json');
  res.status(r.status).send(text);
};
