-- Atomic token-bucket rate limiter.
-- KEYS[1] = bucket key (a Redis hash holding 'tokens' and 'ts')
-- ARGV[1] = capacity            (max tokens)
-- ARGV[2] = refillTokens        (tokens added per refill period)
-- ARGV[3] = refillPeriodMillis  (length of a refill period)
-- ARGV[4] = nowMillis           (caller's clock; keeps time in one place)
-- ARGV[5] = requested           (permits to consume)
-- Returns: { allowed(0|1), remainingTokens, retryAfterMillis }
--
-- The whole read-modify-write is one script, so Redis runs it atomically:
-- no other command interleaves, which is what makes this correct across many
-- application instances sharing a single Redis.

local key       = KEYS[1]
local capacity  = tonumber(ARGV[1])
local refill    = tonumber(ARGV[2])
local period    = tonumber(ARGV[3])
local now       = tonumber(ARGV[4])
local requested = tonumber(ARGV[5])

local state  = redis.call('HMGET', key, 'tokens', 'ts')
local tokens = tonumber(state[1])
local ts     = tonumber(state[2])

if tokens == nil then
  tokens = capacity
  ts = now
end

-- Continuously refill based on elapsed time, capped at capacity.
local elapsed = math.max(0, now - ts)
tokens = math.min(capacity, tokens + (elapsed / period) * refill)

local allowed = 0
local retryAfter = 0
if tokens >= requested then
  allowed = 1
  tokens = tokens - requested
else
  local needed = requested - tokens
  retryAfter = math.ceil((needed / refill) * period)
end

redis.call('HSET', key, 'tokens', tokens, 'ts', now)
-- Expire idle buckets: once enough time passes to fully refill, state is moot.
local fillTime = math.ceil((capacity / refill) * period) + 1000
redis.call('PEXPIRE', key, fillTime)

return { allowed, math.floor(tokens), retryAfter }
