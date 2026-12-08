set -x
cd /work/lineage-23.2
[ -d .repo/manifests ] || repo init -u https://github.com/LineageOS/android.git -b 9776e518de506f610218c4caa6c1fddff46873af --depth=1 --git-lfs --no-clone-bundle
mkdir -p .repo/local_manifests
cp /work/LineageOS_gsi/hbpc/manifest-snapshot.xml .repo/local_manifests/hibreak.xml
rc=1
for i in 1 2 3 4 5 6 7 8; do
  if repo sync -c --optimized-fetch --no-clone-bundle --no-tags -j4 --retry-fetches=5; then rc=0; break; fi
  echo RETRY_ROUND=$i; sleep 180
done
echo SYNC_EXIT=$rc
